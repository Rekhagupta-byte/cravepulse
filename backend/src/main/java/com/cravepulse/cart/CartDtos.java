package com.cravepulse.cart;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public final class CartDtos {

    private CartDtos() {
    }

    public static class AddCartItemRequest {
        @NotNull
        private Long menuItemId;
        @Min(1) @Max(50)
        private int quantity = 1;
        private boolean clearExisting = false;

        public Long getMenuItemId() { return menuItemId; }
        public void setMenuItemId(Long menuItemId) { this.menuItemId = menuItemId; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public boolean isClearExisting() { return clearExisting; }
        public void setClearExisting(boolean clearExisting) { this.clearExisting = clearExisting; }
    }

    public static class UpdateCartItemRequest {
        @Min(1) @Max(50)
        private int quantity;

        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
    }

    public static class CartItemResponse {
        private Long id;
        private Long menuItemId;
        private String name;
        private BigDecimal unitPrice;
        private int quantity;
        private BigDecimal lineTotal;
        private boolean veg;
        private boolean available;

        public CartItemResponse(Long id, Long menuItemId, String name, BigDecimal unitPrice,
                                int quantity, BigDecimal lineTotal, boolean veg, boolean available) {
            this.id = id;
            this.menuItemId = menuItemId;
            this.name = name;
            this.unitPrice = unitPrice;
            this.quantity = quantity;
            this.lineTotal = lineTotal;
            this.veg = veg;
            this.available = available;
        }

        public Long getId() { return id; }
        public Long getMenuItemId() { return menuItemId; }
        public String getName() { return name; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public int getQuantity() { return quantity; }
        public BigDecimal getLineTotal() { return lineTotal; }
        public boolean isVeg() { return veg; }
        public boolean isAvailable() { return available; }
    }

    public static class CartResponse {
        private Long restaurantId;
        private String restaurantName;
        private List<CartItemResponse> items;
        private BigDecimal subtotal;

        public CartResponse(Long restaurantId, String restaurantName,
                            List<CartItemResponse> items, BigDecimal subtotal) {
            this.restaurantId = restaurantId;
            this.restaurantName = restaurantName;
            this.items = items;
            this.subtotal = subtotal;
        }

        public static CartResponse empty() {
            return new CartResponse(null, null, List.of(), BigDecimal.ZERO);
        }

        public Long getRestaurantId() { return restaurantId; }
        public String getRestaurantName() { return restaurantName; }
        public List<CartItemResponse> getItems() { return items; }
        public BigDecimal getSubtotal() { return subtotal; }
    }
}
