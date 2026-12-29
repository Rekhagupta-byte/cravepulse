package com.cravepulse.delivery;

import com.cravepulse.auth.UserPrincipal;
import com.cravepulse.common.ApiResponse;
import com.cravepulse.order.OrderDtos;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/delivery")
public class DeliveryController {

    private final DeliveryService deliveryService;

    public DeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<DeliveryDtos.DeliveryProfileResponse>> profile(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(deliveryService.getOrCreateProfile(principal.getId())));
    }

    @PatchMapping("/availability")
    public ResponseEntity<ApiResponse<DeliveryDtos.DeliveryProfileResponse>> setAvailability(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody DeliveryDtos.AvailabilityRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Availability updated",
                deliveryService.setAvailability(principal.getId(), request.getOnline())));
    }

    @GetMapping("/orders")
    public ResponseEntity<ApiResponse<DeliveryDtos.DeliveryOrdersResponse>> orders(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(deliveryService.getOrders(principal.getId())));
    }

    @PostMapping("/orders/{id}/accept")
    public ResponseEntity<ApiResponse<OrderDtos.OrderResponse>> accept(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Order accepted for delivery",
                deliveryService.acceptOrder(principal.getId(), id)));
    }

    @PostMapping("/orders/{id}/pickup")
    public ResponseEntity<ApiResponse<OrderDtos.OrderResponse>> pickup(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Order marked as picked up",
                deliveryService.markPickedUp(principal.getId(), id)));
    }

    @PostMapping("/orders/{id}/deliver")
    public ResponseEntity<ApiResponse<OrderDtos.OrderResponse>> deliver(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody DeliveryDtos.DeliverRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Order delivered successfully",
                deliveryService.markDelivered(principal.getId(), id, request.getDeliveryCode())));
    }

    @GetMapping("/earnings")
    public ResponseEntity<ApiResponse<DeliveryDtos.DeliveryEarningsResponse>> earnings(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(deliveryService.getEarnings(principal.getId())));
    }
}
