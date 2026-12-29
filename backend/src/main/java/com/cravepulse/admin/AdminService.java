package com.cravepulse.admin;

import com.cravepulse.auth.AuthDtos;
import com.cravepulse.auth.User;
import com.cravepulse.auth.UserRepository;
import com.cravepulse.common.ApiException;
import com.cravepulse.common.PagedResponse;
import com.cravepulse.delivery.DeliveryDtos;
import com.cravepulse.delivery.DeliveryPartner;
import com.cravepulse.delivery.DeliveryPartnerRepository;
import com.cravepulse.order.OrderDtos;
import com.cravepulse.order.OrderRepository;
import com.cravepulse.restaurant.ApprovalStatus;
import com.cravepulse.restaurant.Restaurant;
import com.cravepulse.restaurant.RestaurantDtos;
import com.cravepulse.restaurant.RestaurantRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final DeliveryPartnerRepository deliveryPartnerRepository;
    private final OrderRepository orderRepository;

    public AdminService(
            UserRepository userRepository,
            RestaurantRepository restaurantRepository,
            DeliveryPartnerRepository deliveryPartnerRepository,
            OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.deliveryPartnerRepository = deliveryPartnerRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public AdminDtos.AdminDashboardResponse getDashboard() {
        return new AdminDtos.AdminDashboardResponse(
                userRepository.count(),
                restaurantRepository.count(),
                restaurantRepository.countByApprovalStatus(ApprovalStatus.PENDING),
                deliveryPartnerRepository.countByApprovalStatus(ApprovalStatus.PENDING),
                orderRepository.count(),
                orderRepository.sumPlatformDeliveredRevenue()
        );
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuthDtos.UserResponse> listUsers(int page, int size) {
        return PagedResponse.from(userRepository
                .findAll(PageRequest.of(page, size, Sort.by("id").descending()))
                .map(AuthDtos.UserResponse::from));
    }

    @Transactional
    public AuthDtos.UserResponse setUserActive(Long adminId, Long targetUserId, boolean active) {
        if (adminId.equals(targetUserId) && !active) {
            throw ApiException.badRequest("CANNOT_BLOCK_SELF", "Admin cannot block their own account");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        user.setActive(active);
        return AuthDtos.UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public PagedResponse<RestaurantDtos.RestaurantResponse> listRestaurants(ApprovalStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("id").descending());
        var pageData = status != null
                ? restaurantRepository.findByApprovalStatus(status, pageable)
                : restaurantRepository.findAll(pageable);
        return PagedResponse.from(pageData.map(RestaurantDtos.RestaurantResponse::from));
    }

    @Caching(evict = {
            @CacheEvict(value = "restaurants", allEntries = true),
            @CacheEvict(value = "restaurantMenu", allEntries = true)
    })
    @Transactional
    public RestaurantDtos.RestaurantResponse approveRestaurant(Long restaurantId, ApprovalStatus status) {
        Restaurant r = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> ApiException.notFound("Restaurant not found"));
        r.setApprovalStatus(status);
        if (status != ApprovalStatus.APPROVED) {
            r.setOpen(false);
        }
        return RestaurantDtos.RestaurantResponse.from(restaurantRepository.save(r));
    }

    @Transactional(readOnly = true)
    public PagedResponse<DeliveryDtos.DeliveryProfileResponse> listDeliveryPartners(ApprovalStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("id").descending());
        var pageData = status != null
                ? deliveryPartnerRepository.findByApprovalStatus(status, pageable)
                : deliveryPartnerRepository.findAll(pageable);
        return PagedResponse.from(pageData.map(DeliveryDtos.DeliveryProfileResponse::from));
    }

    @Transactional
    public DeliveryDtos.DeliveryProfileResponse approveDeliveryPartner(Long partnerId, ApprovalStatus status) {
        DeliveryPartner dp = deliveryPartnerRepository.findById(partnerId)
                .orElseThrow(() -> ApiException.notFound("Delivery partner not found"));
        dp.setApprovalStatus(status);
        if (status != ApprovalStatus.APPROVED) {
            dp.setOnline(false);
        }
        return DeliveryDtos.DeliveryProfileResponse.from(deliveryPartnerRepository.save(dp));
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderDtos.OrderResponse> listOrders(int page, int size) {
        return PagedResponse.from(orderRepository
                .findAllWithDetails(PageRequest.of(page, size))
                .map(o -> OrderDtos.OrderResponse.from(o, null)));
    }
}
