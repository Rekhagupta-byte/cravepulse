package com.cravepulse.restaurant;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class RestaurantDtos {

    private RestaurantDtos() {
    }

    public static class RestaurantRequest {
        @NotBlank @Size(max = 150)
        private String name;
        @Size(max = 500)
        private String description;
        @NotBlank @Size(max = 100)
        private String city;
        @NotBlank @Size(max = 100)
        private String cuisine;
        @NotBlank @Size(max = 255)
        private String addressLine;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getCity() { return city; }
        public void setCity(String city) { this.city = city; }
        public String getCuisine() { return cuisine; }
        public void setCuisine(String cuisine) { this.cuisine = cuisine; }
        public String getAddressLine() { return addressLine; }
        public void setAddressLine(String addressLine) { this.addressLine = addressLine; }
    }

    public static class ToggleOpenRequest {
        @NotNull
        private Boolean open;

        public Boolean getOpen() { return open; }
        public void setOpen(Boolean open) { this.open = open; }
    }

    public static class CategoryRequest {
        private Long restaurantId;
        @NotBlank @Size(max = 100)
        private String name;
        private int sortOrder = 0;

        public Long getRestaurantId() { return restaurantId; }
        public void setRestaurantId(Long restaurantId) { this.restaurantId = restaurantId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getSortOrder() { return sortOrder; }
        public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    }

    public static class MenuItemRequest {
        private Long restaurantId;
        @NotNull
        private Long categoryId;
        @NotBlank @Size(max = 150)
        private String name;
        @Size(max = 500)
        private String description;
        @NotNull @DecimalMin(value = "1.00")
        private BigDecimal price;
        private boolean veg = true;
        private boolean available = true;

        public Long getRestaurantId() { return restaurantId; }
        public void setRestaurantId(Long restaurantId) { this.restaurantId = restaurantId; }
        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }
        public boolean isVeg() { return veg; }
        public void setVeg(boolean veg) { this.veg = veg; }
        public boolean isAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }
    }

    public static class RestaurantResponse {
        private Long id;
        private Long ownerId;
        private String name;
        private String description;
        private String city;
        private String cuisine;
        private String addressLine;
        private ApprovalStatus approvalStatus;
        private boolean open;
        private BigDecimal averageRating;
        private int totalRatings;

        public RestaurantResponse() {
        }

        public RestaurantResponse(Long id, Long ownerId, String name, String description, String city,
                                  String cuisine, String addressLine, ApprovalStatus approvalStatus,
                                  boolean open, BigDecimal averageRating, int totalRatings) {
            this.id = id;
            this.ownerId = ownerId;
            this.name = name;
            this.description = description;
            this.city = city;
            this.cuisine = cuisine;
            this.addressLine = addressLine;
            this.approvalStatus = approvalStatus;
            this.open = open;
            this.averageRating = averageRating;
            this.totalRatings = totalRatings;
        }

        public static RestaurantResponse from(Restaurant r) {
            return new RestaurantResponse(r.getId(), r.getOwner().getId(), r.getName(), r.getDescription(),
                    r.getCity(), r.getCuisine(), r.getAddressLine(), r.getApprovalStatus(),
                    r.isOpen(), r.getAverageRating(), r.getTotalRatings());
        }

        public Long getId() { return id; }
        public Long getOwnerId() { return ownerId; }
        public String getName() { return name; }
        public String getDescription() { return description; }
        public String getCity() { return city; }
        public String getCuisine() { return cuisine; }
        public String getAddressLine() { return addressLine; }
        public ApprovalStatus getApprovalStatus() { return approvalStatus; }
        public boolean isOpen() { return open; }
        public BigDecimal getAverageRating() { return averageRating; }
        public int getTotalRatings() { return totalRatings; }
    }

    public static class CategoryResponse {
        private Long id;
        private String name;
        private int sortOrder;

        public CategoryResponse() {
        }

        public CategoryResponse(Long id, String name, int sortOrder) {
            this.id = id;
            this.name = name;
            this.sortOrder = sortOrder;
        }

        public static CategoryResponse from(Category c) {
            return new CategoryResponse(c.getId(), c.getName(), c.getSortOrder());
        }

        public Long getId() { return id; }
        public String getName() { return name; }
        public int getSortOrder() { return sortOrder; }
    }

    public static class MenuItemResponse {
        private Long id;
        private Long restaurantId;
        private Long categoryId;
        private String categoryName;
        private String name;
        private String description;
        private BigDecimal price;
        private boolean veg;
        private String imagePath;
        private boolean available;

        public MenuItemResponse() {
        }

        public MenuItemResponse(Long id, Long restaurantId, Long categoryId, String categoryName,
                                String name, String description, BigDecimal price,
                                boolean veg, String imagePath, boolean available) {
            this.id = id;
            this.restaurantId = restaurantId;
            this.categoryId = categoryId;
            this.categoryName = categoryName;
            this.name = name;
            this.description = description;
            this.price = price;
            this.veg = veg;
            this.imagePath = imagePath;
            this.available = available;
        }

        public static MenuItemResponse from(MenuItem m) {
            return new MenuItemResponse(
                    m.getId(),
                    m.getRestaurant().getId(),
                    m.getCategory().getId(),
                    m.getCategory().getName(),
                    m.getName(),
                    m.getDescription(),
                    m.getPrice(),
                    m.isVeg(),
                    m.getImagePath(),
                    m.isAvailable()
            );
        }

        public Long getId() { return id; }
        public Long getRestaurantId() { return restaurantId; }
        public Long getCategoryId() { return categoryId; }
        public String getCategoryName() { return categoryName; }
        public String getName() { return name; }
        public String getDescription() { return description; }
        public BigDecimal getPrice() { return price; }
        public boolean isVeg() { return veg; }
        public String getImagePath() { return imagePath; }
        public boolean isAvailable() { return available; }
    }

    public static class RestaurantMenuResponse {
        private RestaurantResponse restaurant;
        private List<CategoryResponse> categories;
        private List<MenuItemResponse> items;

        public RestaurantMenuResponse() {
        }

        public RestaurantMenuResponse(RestaurantResponse restaurant,
                                      List<CategoryResponse> categories,
                                      List<MenuItemResponse> items) {
            this.restaurant = restaurant;
            this.categories = categories;
            this.items = items;
        }

        public RestaurantResponse getRestaurant() { return restaurant; }
        public List<CategoryResponse> getCategories() { return categories; }
        public List<MenuItemResponse> getItems() { return items; }
    }
}
