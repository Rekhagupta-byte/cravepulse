package com.cravepulse.order;

import com.cravepulse.auth.UserPrincipal;
import com.cravepulse.common.ApiResponse;
import com.cravepulse.common.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/owner")
public class OwnerOrderController {

    private final OrderService orderService;

    public OwnerOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/orders")
    public ResponseEntity<ApiResponse<PagedResponse<OrderDtos.OrderResponse>>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                orderService.listOwnerOrders(principal.getId(), status, page, Math.min(size, 50))));
    }

    @PatchMapping("/orders/{id}/status")
    public ResponseEntity<ApiResponse<OrderDtos.OrderResponse>> updateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody OrderDtos.OwnerStatusUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Order status updated",
                orderService.updateOwnerOrderStatus(principal.getId(), id, request)));
    }

    @GetMapping("/analytics")
    public ResponseEntity<ApiResponse<OrderDtos.OwnerSalesSummaryResponse>> analytics(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getOwnerSalesSummary(principal.getId())));
    }
}
