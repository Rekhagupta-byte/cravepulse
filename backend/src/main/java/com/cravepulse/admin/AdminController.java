package com.cravepulse.admin;

import com.cravepulse.auth.AuthDtos;
import com.cravepulse.auth.UserPrincipal;
import com.cravepulse.common.ApiResponse;
import com.cravepulse.common.PagedResponse;
import com.cravepulse.delivery.DeliveryDtos;
import com.cravepulse.order.OrderDtos;
import com.cravepulse.restaurant.ApprovalStatus;
import com.cravepulse.restaurant.RestaurantDtos;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<AdminDtos.AdminDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getDashboard()));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PagedResponse<AuthDtos.UserResponse>>> users(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listUsers(page, Math.min(size, 50))));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse<AuthDtos.UserResponse>> setUserStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody AdminDtos.UserStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("User status updated",
                adminService.setUserActive(principal.getId(), id, request.getActive())));
    }

    @GetMapping("/restaurants")
    public ResponseEntity<ApiResponse<PagedResponse<RestaurantDtos.RestaurantResponse>>> restaurants(
            @RequestParam(required = false) ApprovalStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listRestaurants(status, page, Math.min(size, 50))));
    }

    @PatchMapping("/restaurants/{id}/approval")
    public ResponseEntity<ApiResponse<RestaurantDtos.RestaurantResponse>> approveRestaurant(
            @PathVariable Long id,
            @Valid @RequestBody AdminDtos.ApprovalRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Restaurant approval updated",
                adminService.approveRestaurant(id, request.getStatus())));
    }

    @GetMapping("/delivery-partners")
    public ResponseEntity<ApiResponse<PagedResponse<DeliveryDtos.DeliveryProfileResponse>>> deliveryPartners(
            @RequestParam(required = false) ApprovalStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                adminService.listDeliveryPartners(status, page, Math.min(size, 50))));
    }

    @PatchMapping("/delivery-partners/{id}/approval")
    public ResponseEntity<ApiResponse<DeliveryDtos.DeliveryProfileResponse>> approveDeliveryPartner(
            @PathVariable Long id,
            @Valid @RequestBody AdminDtos.ApprovalRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Delivery partner approval updated",
                adminService.approveDeliveryPartner(id, request.getStatus())));
    }

    @GetMapping("/orders")
    public ResponseEntity<ApiResponse<PagedResponse<OrderDtos.OrderResponse>>> orders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listOrders(page, Math.min(size, 50))));
    }
}
