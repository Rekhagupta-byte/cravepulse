package com.cravepulse.restaurant;

import com.cravepulse.common.ApiResponse;
import com.cravepulse.common.PagedResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/restaurants")
public class RestaurantController {

    private final RestaurantService restaurantService;

    public RestaurantController(RestaurantService restaurantService) {
        this.restaurantService = restaurantService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<RestaurantDtos.RestaurantResponse>>> browse(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String cuisine,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                restaurantService.browseApproved(search, city, cuisine, page, Math.min(size, 50))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RestaurantDtos.RestaurantResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(restaurantService.getPublicById(id)));
    }

    @GetMapping("/{id}/menu")
    public ResponseEntity<ApiResponse<RestaurantDtos.RestaurantMenuResponse>> getMenu(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(restaurantService.getPublicMenu(id)));
    }
}
