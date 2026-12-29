package com.cravepulse.cart;

import com.cravepulse.auth.UserPrincipal;
import com.cravepulse.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<CartDtos.CartResponse>> getCart(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(cartService.getCart(principal.getId())));
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> clearCart(
            @AuthenticationPrincipal UserPrincipal principal) {
        cartService.clearCart(principal.getId());
        return ResponseEntity.ok(ApiResponse.ok("Cart cleared", null));
    }

    @PostMapping("/items")
    public ResponseEntity<ApiResponse<CartDtos.CartResponse>> addItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CartDtos.AddCartItemRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Item added to cart",
                cartService.addItem(principal.getId(), request)));
    }

    @PutMapping("/items/{id}")
    public ResponseEntity<ApiResponse<CartDtos.CartResponse>> updateItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CartDtos.UpdateCartItemRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Cart updated",
                cartService.updateItem(principal.getId(), id, request)));
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<ApiResponse<CartDtos.CartResponse>> removeItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Item removed from cart",
                cartService.removeItem(principal.getId(), id)));
    }
}
