package com.cravepulse.delivery;

import com.cravepulse.auth.User;
import com.cravepulse.auth.UserRepository;
import com.cravepulse.common.ApiException;
import com.cravepulse.order.Order;
import com.cravepulse.order.OrderDtos;
import com.cravepulse.order.OrderRepository;
import com.cravepulse.order.OrderStateMachine;
import com.cravepulse.order.OrderStatus;
import com.cravepulse.order.OrderStatusHistory;
import com.cravepulse.order.OrderStatusHistoryRepository;
import com.cravepulse.realtime.OrderEventPublisher;
import com.cravepulse.restaurant.ApprovalStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DeliveryService {

    private final DeliveryPartnerRepository partnerRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final OrderEventPublisher eventPublisher;

    public DeliveryService(
            DeliveryPartnerRepository partnerRepository,
            UserRepository userRepository,
            OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository,
            OrderEventPublisher eventPublisher) {
        this.partnerRepository = partnerRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.historyRepository = historyRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public DeliveryDtos.DeliveryProfileResponse getOrCreateProfile(Long userId) {
        DeliveryPartner partner = getOrCreatePartnerEntity(userId);
        return DeliveryDtos.DeliveryProfileResponse.from(partner);
    }

    @Transactional
    public DeliveryDtos.DeliveryProfileResponse setAvailability(Long userId, boolean online) {
        DeliveryPartner partner = getOrCreatePartnerEntity(userId);
        if (online && partner.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw ApiException.conflict("NOT_APPROVED", "Delivery partner must be approved before going online");
        }
        partner.setOnline(online);
        return DeliveryDtos.DeliveryProfileResponse.from(partnerRepository.save(partner));
    }

    @Transactional(readOnly = true)
    public DeliveryDtos.DeliveryOrdersResponse getOrders(Long userId) {
        DeliveryPartner partner = getOrCreatePartnerEntity(userId);
        List<OrderDtos.OrderResponse> active = orderRepository.findActiveByPartnerId(partner.getId())
                .stream()
                .map(o -> OrderDtos.OrderResponse.from(o, null))
                .toList();

        List<OrderDtos.OrderResponse> available = (partner.isOnline() && active.isEmpty())
                ? orderRepository.findAvailableForDelivery().stream()
                    .map(o -> OrderDtos.OrderResponse.from(o, null))
                    .toList()
                : List.of();

        return new DeliveryDtos.DeliveryOrdersResponse(active, available);
    }

    @Transactional
    public OrderDtos.OrderResponse acceptOrder(Long userId, Long orderId) {
        DeliveryPartner partner = getOrCreatePartnerEntity(userId);
        if (partner.getApprovalStatus() != ApprovalStatus.APPROVED || !partner.isOnline()) {
            throw ApiException.conflict("PARTNER_UNAVAILABLE", "You must be approved and online to accept orders");
        }
        if (orderRepository.countActiveByPartnerId(partner.getId()) > 0) {
            throw ApiException.conflict("ACTIVE_DELIVERY_EXISTS",
                    "You can hold at most one active delivery at a time");
        }

        int updated = orderRepository.assignDeliveryPartnerAtomically(orderId, partner);
        if (updated == 0) {
            throw ApiException.conflict("ORDER_ALREADY_CLAIMED",
                    "Order is no longer available or was accepted by another partner");
        }

        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found"));
        historyRepository.save(OrderStatusHistory.create(
                order, OrderStatus.READY_FOR_PICKUP, OrderStatus.READY_FOR_PICKUP,
                userId, "DELIVERY_PARTNER", "Delivery partner assigned"));
        eventPublisher.publishOrderUpdate(order);

        return OrderDtos.OrderResponse.from(order, null);
    }

    @Transactional
    public OrderDtos.OrderResponse markPickedUp(Long userId, Long orderId) {
        DeliveryPartner partner = getOrCreatePartnerEntity(userId);
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found"));

        if (order.getDeliveryPartner() == null || !order.getDeliveryPartner().getId().equals(partner.getId())) {
            throw ApiException.forbidden("You are not assigned to this order");
        }

        OrderStatus previous = order.getStatus();
        OrderStateMachine.validateTransition(previous, OrderStatus.PICKED_UP);
        order.setStatus(OrderStatus.PICKED_UP);
        orderRepository.save(order);

        historyRepository.save(OrderStatusHistory.create(
                order, previous, OrderStatus.PICKED_UP, userId, "DELIVERY_PARTNER", "Order picked up"));
        eventPublisher.publishOrderUpdate(order);

        return OrderDtos.OrderResponse.from(order, null);
    }

    @Transactional
    public OrderDtos.OrderResponse markDelivered(Long userId, Long orderId, String deliveryCode) {
        DeliveryPartner partner = getOrCreatePartnerEntity(userId);
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found"));

        if (order.getDeliveryPartner() == null || !order.getDeliveryPartner().getId().equals(partner.getId())) {
            throw ApiException.forbidden("You are not assigned to this order");
        }
        if (!order.getDeliveryCode().equals(deliveryCode.trim())) {
            throw ApiException.badRequest("INVALID_DELIVERY_CODE", "Incorrect 4-digit delivery confirmation code");
        }

        OrderStatus previous = order.getStatus();
        OrderStateMachine.validateTransition(previous, OrderStatus.DELIVERED);
        order.setStatus(OrderStatus.DELIVERED);
        orderRepository.save(order);

        partner.setTotalEarnings(partner.getTotalEarnings().add(order.getDeliveryFee()));
        partnerRepository.save(partner);

        historyRepository.save(OrderStatusHistory.create(
                order, previous, OrderStatus.DELIVERED, userId, "DELIVERY_PARTNER", "Order delivered"));
        eventPublisher.publishOrderUpdate(order);

        return OrderDtos.OrderResponse.from(order, null);
    }

    @Transactional(readOnly = true)
    public DeliveryDtos.DeliveryEarningsResponse getEarnings(Long userId) {
        DeliveryPartner partner = getOrCreatePartnerEntity(userId);
        return new DeliveryDtos.DeliveryEarningsResponse(partner.getTotalEarnings(), partner.isOnline());
    }

    private DeliveryPartner getOrCreatePartnerEntity(Long userId) {
        return partnerRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> ApiException.notFound("User not found"));
            DeliveryPartner dp = new DeliveryPartner();
            dp.setUser(user);
            dp.setVehicleType("BIKE");
            dp.setApprovalStatus(ApprovalStatus.PENDING);
            dp.setOnline(false);
            return partnerRepository.save(dp);
        });
    }
}
