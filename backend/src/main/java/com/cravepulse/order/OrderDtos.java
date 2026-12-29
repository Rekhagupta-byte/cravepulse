package com.cravepulse.order;

import com.cravepulse.payment.PaymentDtos;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {
    }

    public static class PlaceOrderRequest {
        @NotNull
        private Long addressId;
        @NotNull
        private PaymentMethod paymentMethod;
        @NotBlank @Size(max = 100)
        private String idempotencyKey;

        public Long getAddressId() { return addressId; }
        public void setAddressId(Long addressId) { this.addressId = addressId; }
        public PaymentMethod getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }
        public String getIdempotencyKey() { return idempotencyKey; }
        public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    }

    public static class CancelOrderRequest {
        @Size(max = 255)
        private String reason;

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class OwnerStatusUpdateRequest {
        @NotNull
        private OrderStatus status;
        @Size(max = 255)
        private String reason;

        public OrderStatus getStatus() { return status; }
        public void setStatus(OrderStatus status) { this.status = status; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class ReviewRequest {
        @Min(1) @Max(5)
        private int rating;
        @Size(max = 500)
        private String comment;

        public int getRating() { return rating; }
        public void setRating(int rating) { this.rating = rating; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
    }

    public static class ReviewResponse {
        private Long id;
        private Long orderId;
        private int rating;
        private String comment;
        private Instant createdAt;

        public ReviewResponse(Long id, Long orderId, int rating, String comment, Instant createdAt) {
            this.id = id;
            this.orderId = orderId;
            this.rating = rating;
            this.comment = comment;
            this.createdAt = createdAt;
        }

        public Long getId() { return id; }
        public Long getOrderId() { return orderId; }
        public int getRating() { return rating; }
        public String getComment() { return comment; }
        public Instant getCreatedAt() { return createdAt; }
    }

    public static class OrderItemResponse {
        private Long id;
        private Long menuItemId;
        private String itemName;
        private BigDecimal unitPrice;
        private int quantity;
        private BigDecimal lineTotal;

        public OrderItemResponse(Long id, Long menuItemId, String itemName,
                                 BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
            this.id = id;
            this.menuItemId = menuItemId;
            this.itemName = itemName;
            this.unitPrice = unitPrice;
            this.quantity = quantity;
            this.lineTotal = lineTotal;
        }

        public static OrderItemResponse from(OrderItem item) {
            return new OrderItemResponse(item.getId(), item.getMenuItem().getId(),
                    item.getItemName(), item.getUnitPrice(), item.getQuantity(), item.getLineTotal());
        }

        public Long getId() { return id; }
        public Long getMenuItemId() { return menuItemId; }
        public String getItemName() { return itemName; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public int getQuantity() { return quantity; }
        public BigDecimal getLineTotal() { return lineTotal; }
    }

    public static class StatusHistoryResponse {
        private OrderStatus fromStatus;
        private OrderStatus toStatus;
        private String actorRole;
        private String note;
        private Instant createdAt;

        public StatusHistoryResponse(OrderStatus fromStatus, OrderStatus toStatus,
                                     String actorRole, String note, Instant createdAt) {
            this.fromStatus = fromStatus;
            this.toStatus = toStatus;
            this.actorRole = actorRole;
            this.note = note;
            this.createdAt = createdAt;
        }

        public static StatusHistoryResponse from(OrderStatusHistory h) {
            return new StatusHistoryResponse(h.getFromStatus(), h.getToStatus(),
                    h.getActorRole(), h.getNote(), h.getCreatedAt());
        }

        public OrderStatus getFromStatus() { return fromStatus; }
        public OrderStatus getToStatus() { return toStatus; }
        public String getActorRole() { return actorRole; }
        public String getNote() { return note; }
        public Instant getCreatedAt() { return createdAt; }
    }

    public static class OrderResponse {
        private Long id;
        private Long restaurantId;
        private String restaurantName;
        private Long customerId;
        private Long deliveryPartnerId;
        private OrderStatus status;
        private PaymentMethod paymentMethod;
        private BigDecimal subtotalAmount;
        private BigDecimal deliveryFee;
        private BigDecimal taxAmount;
        private BigDecimal totalAmount;
        private String deliveryCity;
        private String deliveryLine1;
        private String deliveryName;
        private String deliveryPhone;
        private Instant createdAt;
        private List<OrderItemResponse> items;
        private PaymentDtos.PaymentInitiationResponse payment;

        public OrderResponse(Long id, Long restaurantId, String restaurantName, Long customerId,
                             Long deliveryPartnerId, OrderStatus status, PaymentMethod paymentMethod,
                             BigDecimal subtotalAmount, BigDecimal deliveryFee, BigDecimal taxAmount,
                             BigDecimal totalAmount, String deliveryCity, String deliveryLine1,
                             String deliveryName, String deliveryPhone, Instant createdAt,
                             List<OrderItemResponse> items,
                             PaymentDtos.PaymentInitiationResponse payment) {
            this.id = id;
            this.restaurantId = restaurantId;
            this.restaurantName = restaurantName;
            this.customerId = customerId;
            this.deliveryPartnerId = deliveryPartnerId;
            this.status = status;
            this.paymentMethod = paymentMethod;
            this.subtotalAmount = subtotalAmount;
            this.deliveryFee = deliveryFee;
            this.taxAmount = taxAmount;
            this.totalAmount = totalAmount;
            this.deliveryCity = deliveryCity;
            this.deliveryLine1 = deliveryLine1;
            this.deliveryName = deliveryName;
            this.deliveryPhone = deliveryPhone;
            this.createdAt = createdAt;
            this.items = items;
            this.payment = payment;
        }

        public static OrderResponse from(Order o, PaymentDtos.PaymentInitiationResponse payment) {
            List<OrderItemResponse> itemDtos = o.getItems() != null
                    ? o.getItems().stream().map(OrderItemResponse::from).toList()
                    : List.of();
            return new OrderResponse(
                    o.getId(), o.getRestaurant().getId(), o.getRestaurant().getName(),
                    o.getCustomer().getId(),
                    o.getDeliveryPartner() != null ? o.getDeliveryPartner().getId() : null,
                    o.getStatus(), o.getPaymentMethod(),
                    o.getSubtotalAmount(), o.getDeliveryFee(), o.getTaxAmount(), o.getTotalAmount(),
                    o.getDeliveryCity(), o.getDeliveryLine1(), o.getDeliveryName(), o.getDeliveryPhone(),
                    o.getCreatedAt(), itemDtos, payment
            );
        }

        public Long getId() { return id; }
        public Long getRestaurantId() { return restaurantId; }
        public String getRestaurantName() { return restaurantName; }
        public Long getCustomerId() { return customerId; }
        public Long getDeliveryPartnerId() { return deliveryPartnerId; }
        public OrderStatus getStatus() { return status; }
        public PaymentMethod getPaymentMethod() { return paymentMethod; }
        public BigDecimal getSubtotalAmount() { return subtotalAmount; }
        public BigDecimal getDeliveryFee() { return deliveryFee; }
        public BigDecimal getTaxAmount() { return taxAmount; }
        public BigDecimal getTotalAmount() { return totalAmount; }
        public String getDeliveryCity() { return deliveryCity; }
        public String getDeliveryLine1() { return deliveryLine1; }
        public String getDeliveryName() { return deliveryName; }
        public String getDeliveryPhone() { return deliveryPhone; }
        public Instant getCreatedAt() { return createdAt; }
        public List<OrderItemResponse> getItems() { return items; }
        public PaymentDtos.PaymentInitiationResponse getPayment() { return payment; }
    }

    public static class OrderDetailResponse extends OrderResponse {
        private List<OrderItemResponse> items;
        private List<StatusHistoryResponse> history;
        private String deliveryCode;
        private boolean reviewed;

        public OrderDetailResponse(Order o, List<OrderItemResponse> items,
                                   List<StatusHistoryResponse> history,
                                   String deliveryCode, boolean reviewed,
                                   PaymentDtos.PaymentInitiationResponse payment) {
            super(o.getId(), o.getRestaurant().getId(), o.getRestaurant().getName(),
                    o.getCustomer().getId(),
                    o.getDeliveryPartner() != null ? o.getDeliveryPartner().getId() : null,
                    o.getStatus(), o.getPaymentMethod(),
                    o.getSubtotalAmount(), o.getDeliveryFee(), o.getTaxAmount(), o.getTotalAmount(),
                    o.getDeliveryCity(), o.getDeliveryLine1(), o.getDeliveryName(), o.getDeliveryPhone(),
                    o.getCreatedAt(), items, payment);
            this.items = items;
            this.history = history;
            this.deliveryCode = deliveryCode;
            this.reviewed = reviewed;
        }

        public List<OrderItemResponse> getItems() { return items; }
        public List<StatusHistoryResponse> getHistory() { return history; }
        public String getDeliveryCode() { return deliveryCode; }
        public boolean isReviewed() { return reviewed; }
    }

    public static class OwnerSalesSummaryResponse {
        private long deliveredOrders;
        private BigDecimal totalRevenue;

        public OwnerSalesSummaryResponse(long deliveredOrders, BigDecimal totalRevenue) {
            this.deliveredOrders = deliveredOrders;
            this.totalRevenue = totalRevenue;
        }

        public long getDeliveredOrders() { return deliveredOrders; }
        public BigDecimal getTotalRevenue() { return totalRevenue; }
    }
}
