package com.cravepulse.order;

import com.cravepulse.auth.User;
import com.cravepulse.cart.Cart;
import com.cravepulse.cart.CartItem;
import com.cravepulse.cart.CartRepository;
import com.cravepulse.common.ApiException;
import com.cravepulse.common.PagedResponse;
import com.cravepulse.payment.PaymentDtos;
import com.cravepulse.payment.PaymentRepository;
import com.cravepulse.payment.PaymentService;
import com.cravepulse.realtime.OrderEventPublisher;
import com.cravepulse.restaurant.ApprovalStatus;
import com.cravepulse.restaurant.MenuItem;
import com.cravepulse.restaurant.Restaurant;
import com.cravepulse.restaurant.RestaurantRepository;
import com.cravepulse.user.Address;
import com.cravepulse.user.AddressRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.util.List;
import java.util.Set;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    @Value("${app.order.delivery-fee:30.00}")
    private BigDecimal deliveryFee;
    @Value("${app.order.tax-rate:0.05}")
    private BigDecimal taxRate;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Set<OrderStatus> OWNER_ALLOWED_TARGETS = Set.of(
            OrderStatus.ACCEPTED, OrderStatus.REJECTED, OrderStatus.PREPARING, OrderStatus.READY_FOR_PICKUP
    );

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final CartRepository cartRepository;
    private final AddressRepository addressRepository;
    private final ReviewRepository reviewRepository;
    private final RestaurantRepository restaurantRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentService paymentService;
    private final OrderEventPublisher eventPublisher;
    private final String razorpayKeyId;

    public OrderService(
            OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository,
            CartRepository cartRepository,
            AddressRepository addressRepository,
            ReviewRepository reviewRepository,
            RestaurantRepository restaurantRepository,
            PaymentRepository paymentRepository,
            PaymentService paymentService,
            OrderEventPublisher eventPublisher,
            @Value("${app.razorpay.key-id}") String razorpayKeyId) {
        this.orderRepository = orderRepository;
        this.historyRepository = historyRepository;
        this.cartRepository = cartRepository;
        this.addressRepository = addressRepository;
        this.reviewRepository = reviewRepository;
        this.restaurantRepository = restaurantRepository;
        this.paymentRepository = paymentRepository;
        this.paymentService = paymentService;
        this.eventPublisher = eventPublisher;
        this.razorpayKeyId = razorpayKeyId;
    }

    @Transactional
    public OrderDtos.OrderResponse placeOrder(Long customerId, OrderDtos.PlaceOrderRequest req) {
        Order existing = orderRepository
                .findByCustomerIdAndIdempotencyKey(customerId, req.getIdempotencyKey().trim())
                .orElse(null);
        if (existing != null) {
            PaymentDtos.PaymentInitiationResponse existingPayment = resolveExistingPayment(existing);
            return OrderDtos.OrderResponse.from(existing, existingPayment);
        }

        Cart cart = cartRepository.findByCustomerIdWithItems(customerId)
                .orElseThrow(() -> ApiException.badRequest("EMPTY_CART", "Your cart is empty"));
        if (cart.getItems().isEmpty()) {
            throw ApiException.badRequest("EMPTY_CART", "Your cart is empty");
        }

        Restaurant restaurant = cart.getRestaurant();
        if (restaurant.getApprovalStatus() != ApprovalStatus.APPROVED || !restaurant.isOpen()) {
            throw ApiException.conflict("RESTAURANT_UNAVAILABLE", "Restaurant is currently closed or unavailable");
        }

        Address address = addressRepository.findByIdAndUserId(req.getAddressId(), customerId)
                .orElseThrow(() -> ApiException.notFound("Delivery address not found"));

        User customer = cart.getCustomer();
        Order order = new Order();
        order.setCustomer(customer);
        order.setRestaurant(restaurant);
        order.setPaymentMethod(req.getPaymentMethod());
        order.setStatus(req.getPaymentMethod() == PaymentMethod.COD
                ? OrderStatus.PLACED
                : OrderStatus.PAYMENT_PENDING);
        order.setIdempotencyKey(req.getIdempotencyKey().trim());
        order.setDeliveryCode(String.valueOf(1000 + SECURE_RANDOM.nextInt(9000)));

        // Snapshot delivery address
        order.setDeliveryName(customer.getName());
        order.setDeliveryPhone(customer.getPhone());
        order.setDeliveryLine1(address.getLine1());
        order.setDeliveryLine2(address.getLine2());
        order.setDeliveryCity(address.getCity());
        order.setDeliveryState(address.getState());
        order.setDeliveryPostalCode(address.getPostalCode());

        // Authoritative server-side price calculation and item snapshot
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem ci : cart.getItems()) {
            MenuItem mi = ci.getMenuItem();
            if (!mi.isAvailable()) {
                throw ApiException.conflict("ITEM_UNAVAILABLE",
                        "Item '" + mi.getName() + "' is no longer available");
            }
            BigDecimal lineTotal = mi.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);

            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setMenuItem(mi);
            oi.setItemName(mi.getName());
            oi.setUnitPrice(mi.getPrice());
            oi.setQuantity(ci.getQuantity());
            oi.setLineTotal(lineTotal);
            order.getItems().add(oi);
        }

        BigDecimal tax = subtotal.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(deliveryFee).add(tax).setScale(2, RoundingMode.HALF_UP);
        order.setSubtotalAmount(subtotal);
        order.setDeliveryFee(deliveryFee);
        order.setTaxAmount(tax);
        order.setTotalAmount(total);

        Order saved = orderRepository.save(order);
        historyRepository.save(OrderStatusHistory.create(
                saved, null, saved.getStatus(), customerId, "CUSTOMER", "Order created"));

        cartRepository.delete(cart);

        PaymentDtos.PaymentInitiationResponse paymentInfo = null;
        if (saved.getPaymentMethod() == PaymentMethod.RAZORPAY) {
            paymentInfo = paymentService.createPaymentForOrder(saved);
        } else {
            eventPublisher.publishOrderUpdate(saved);
        }

        log.info("Order placed id={} customerId={} method={} total={}",
                saved.getId(), customerId, saved.getPaymentMethod(), saved.getTotalAmount());
        return OrderDtos.OrderResponse.from(saved, paymentInfo);
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderDtos.OrderResponse> listCustomerOrders(Long customerId, int page, int size) {
        Page<OrderDtos.OrderResponse> result = orderRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId, PageRequest.of(page, size))
                .map(o -> OrderDtos.OrderResponse.from(o, null));
        return PagedResponse.from(result);
    }

    @Transactional(readOnly = true)
    public OrderDtos.OrderDetailResponse getCustomerOrderDetail(Long customerId, Long orderId) {
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found"));
        if (!order.getCustomer().getId().equals(customerId)) {
            throw ApiException.forbidden("You do not own this order");
        }
        return toDetailResponse(order, true);
    }

    @Transactional
    public OrderDtos.OrderResponse cancelOrder(Long customerId, Long orderId, String reason) {
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found"));
        if (!order.getCustomer().getId().equals(customerId)) {
            throw ApiException.forbidden("You do not own this order");
        }

        OrderStatus previous = order.getStatus();
        if (previous != OrderStatus.PAYMENT_PENDING && previous != OrderStatus.PLACED) {
            throw ApiException.conflict("CANNOT_CANCEL",
                    "Orders can only be cancelled before restaurant acceptance");
        }

        OrderStateMachine.validateTransition(previous, OrderStatus.CANCELLED);
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancellationReason(reason != null ? reason.trim() : "Cancelled by customer");
        orderRepository.save(order);

        historyRepository.save(OrderStatusHistory.create(
                order, previous, OrderStatus.CANCELLED, customerId, "CUSTOMER", order.getCancellationReason()));
        paymentService.refundIfPaid(order, order.getCancellationReason());
        eventPublisher.publishOrderUpdate(order);

        return OrderDtos.OrderResponse.from(order, null);
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderDtos.OrderResponse> listOwnerOrders(Long ownerId, OrderStatus status, int page, int size) {
        Page<OrderDtos.OrderResponse> result = orderRepository
                .findByOwnerIdAndStatus(ownerId, status, PageRequest.of(page, size))
                .map(o -> OrderDtos.OrderResponse.from(o, null));
        return PagedResponse.from(result);
    }

    @Transactional
    public OrderDtos.OrderResponse updateOwnerOrderStatus(Long ownerId, Long orderId, OrderDtos.OwnerStatusUpdateRequest req) {
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found"));
        if (!order.getRestaurant().getOwner().getId().equals(ownerId)) {
            throw ApiException.forbidden("You do not own this restaurant");
        }
        if (!OWNER_ALLOWED_TARGETS.contains(req.getStatus())) {
            throw ApiException.forbidden("Restaurant owner cannot set order status to " + req.getStatus());
        }

        OrderStatus previous = order.getStatus();
        OrderStateMachine.validateTransition(previous, req.getStatus());
        order.setStatus(req.getStatus());
        if (req.getStatus() == OrderStatus.REJECTED && req.getReason() != null) {
            order.setCancellationReason(req.getReason().trim());
        }
        orderRepository.save(order);

        historyRepository.save(OrderStatusHistory.create(
                order, previous, req.getStatus(), ownerId, "RESTAURANT_OWNER", req.getReason()));

        if (req.getStatus() == OrderStatus.REJECTED) {
            paymentService.refundIfPaid(order, "Order rejected by restaurant");
        }
        eventPublisher.publishOrderUpdate(order);

        return OrderDtos.OrderResponse.from(order, null);
    }

    @Transactional(readOnly = true)
    public OrderDtos.OwnerSalesSummaryResponse getOwnerSalesSummary(Long ownerId) {
        long count = orderRepository.countDeliveredByOwner(ownerId);
        BigDecimal revenue = orderRepository.sumDeliveredRevenueByOwner(ownerId);
        return new OrderDtos.OwnerSalesSummaryResponse(count, revenue);
    }

    @Caching(evict = {
            @CacheEvict(value = "restaurants", allEntries = true),
            @CacheEvict(value = "restaurantMenu", allEntries = true)
    })
    @Transactional
    public OrderDtos.ReviewResponse submitReview(Long customerId, Long orderId, OrderDtos.ReviewRequest req) {
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found"));
        if (!order.getCustomer().getId().equals(customerId)) {
            throw ApiException.forbidden("You do not own this order");
        }
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw ApiException.conflict("ORDER_NOT_DELIVERED", "Only delivered orders can be reviewed");
        }
        if (reviewRepository.existsByOrderId(orderId)) {
            throw ApiException.conflict("ALREADY_REVIEWED", "This order has already been reviewed");
        }

        Review review = new Review();
        review.setOrder(order);
        review.setCustomer(order.getCustomer());
        review.setRestaurant(order.getRestaurant());
        review.setRating(req.getRating());
        review.setComment(req.getComment() != null ? req.getComment().trim() : null);
        Review saved = reviewRepository.save(review);

        Restaurant restaurant = order.getRestaurant();
        BigDecimal avg = reviewRepository.averageRatingForRestaurant(restaurant.getId())
                .setScale(2, RoundingMode.HALF_UP);
        long total = reviewRepository.countByRestaurantId(restaurant.getId());
        restaurant.setAverageRating(avg);
        restaurant.setTotalRatings((int) total);
        restaurantRepository.save(restaurant);

        return new OrderDtos.ReviewResponse(
                saved.getId(), orderId, saved.getRating(), saved.getComment(), saved.getCreatedAt());
    }

    private OrderDtos.OrderDetailResponse toDetailResponse(Order order, boolean includeDeliveryCode) {
        List<OrderDtos.OrderItemResponse> items = order.getItems().stream()
                .map(OrderDtos.OrderItemResponse::from)
                .toList();
        List<OrderDtos.StatusHistoryResponse> history = historyRepository
                .findByOrderIdOrderByCreatedAtAscIdAsc(order.getId())
                .stream()
                .map(OrderDtos.StatusHistoryResponse::from)
                .toList();
        boolean reviewed = reviewRepository.existsByOrderId(order.getId());
        PaymentDtos.PaymentInitiationResponse payment = resolveExistingPayment(order);
        return new OrderDtos.OrderDetailResponse(
                order, items, history, includeDeliveryCode ? order.getDeliveryCode() : null, reviewed, payment);
    }

    private PaymentDtos.PaymentInitiationResponse resolveExistingPayment(Order order) {
        if (order.getStatus() != OrderStatus.PAYMENT_PENDING) {
            return null;
        }
        return paymentRepository.findTopByOrderIdOrderByIdDesc(order.getId())
                .map(p -> new PaymentDtos.PaymentInitiationResponse(
                        order.getId(), p.getRazorpayOrderId(), razorpayKeyId,
                        p.getAmount(), "INR", razorpayKeyId.contains("dummy")))
                .orElse(null);
    }
}

