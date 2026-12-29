package com.cravepulse.restaurant;

import com.cravepulse.auth.UserPrincipal;
import com.cravepulse.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/owner")
public class OwnerRestaurantController {

    private final RestaurantService restaurantService;

    public OwnerRestaurantController(RestaurantService restaurantService) {
        this.restaurantService = restaurantService;
    }

    @GetMapping("/restaurants")
    public ResponseEntity<ApiResponse<List<RestaurantDtos.RestaurantResponse>>> myRestaurants(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(restaurantService.getOwnerRestaurants(principal.getId())));
    }

    @GetMapping("/restaurant")
    public ResponseEntity<ApiResponse<RestaurantDtos.RestaurantMenuResponse>> myRestaurantMenu(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long restaurantId) {
        return ResponseEntity.ok(ApiResponse.ok(
                restaurantService.getOwnerMenu(principal.getId(), restaurantId)));
    }

    @PostMapping("/restaurant")
    public ResponseEntity<ApiResponse<RestaurantDtos.RestaurantResponse>> createRestaurant(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RestaurantDtos.RestaurantRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Restaurant created and pending approval",
                        restaurantService.createRestaurant(principal.getId(), request)));
    }

    @PutMapping("/restaurant")
    public ResponseEntity<ApiResponse<RestaurantDtos.RestaurantResponse>> updateRestaurant(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long restaurantId,
            @Valid @RequestBody RestaurantDtos.RestaurantRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Restaurant updated",
                restaurantService.updateRestaurant(principal.getId(), restaurantId, request)));
    }

    @PatchMapping("/restaurant/open")
    public ResponseEntity<ApiResponse<RestaurantDtos.RestaurantResponse>> toggleOpen(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long restaurantId,
            @Valid @RequestBody RestaurantDtos.ToggleOpenRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Restaurant availability updated",
                restaurantService.setOpen(principal.getId(), restaurantId, request.getOpen())));
    }

    @PostMapping("/categories")
    public ResponseEntity<ApiResponse<RestaurantDtos.CategoryResponse>> createCategory(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RestaurantDtos.CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Category created",
                        restaurantService.createCategory(principal.getId(), request)));
    }

    @PutMapping("/categories/{id}")
    public ResponseEntity<ApiResponse<RestaurantDtos.CategoryResponse>> updateCategory(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody RestaurantDtos.CategoryRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Category updated",
                restaurantService.updateCategory(principal.getId(), id, request)));
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        restaurantService.deleteCategory(principal.getId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Category deleted", null));
    }

    @PostMapping("/menu-items")
    public ResponseEntity<ApiResponse<RestaurantDtos.MenuItemResponse>> createMenuItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RestaurantDtos.MenuItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Menu item created",
                        restaurantService.createMenuItem(principal.getId(), request)));
    }

    @PutMapping("/menu-items/{id}")
    public ResponseEntity<ApiResponse<RestaurantDtos.MenuItemResponse>> updateMenuItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody RestaurantDtos.MenuItemRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Menu item updated",
                restaurantService.updateMenuItem(principal.getId(), id, request)));
    }

    @DeleteMapping("/menu-items/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteMenuItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        restaurantService.deleteMenuItem(principal.getId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Menu item deleted", null));
    }

    @PostMapping("/menu-items/{id}/image")
    public ResponseEntity<ApiResponse<RestaurantDtos.MenuItemResponse>> uploadImage(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.ok("Image uploaded",
                restaurantService.uploadMenuImage(principal.getId(), id, file)));
    }
}
