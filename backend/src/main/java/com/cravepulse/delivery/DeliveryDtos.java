package com.cravepulse.delivery;

import com.cravepulse.order.OrderDtos;
import com.cravepulse.restaurant.ApprovalStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.util.List;

public final class DeliveryDtos {

    private DeliveryDtos() {
    }

    public static class AvailabilityRequest {
        @NotNull
        private Boolean online;

        public Boolean getOnline() { return online; }
        public void setOnline(Boolean online) { this.online = online; }
    }

    public static class DeliverRequest {
        @NotBlank
        @Pattern(regexp = "^\\d{4}$", message = "Delivery code must be 4 digits")
        private String deliveryCode;

        public String getDeliveryCode() { return deliveryCode; }
        public void setDeliveryCode(String deliveryCode) { this.deliveryCode = deliveryCode; }
    }

    public static class DeliveryProfileResponse {
        private Long id;
        private Long userId;
        private String name;
        private String phone;
        private String vehicleType;
        private String vehicleNumber;
        private ApprovalStatus approvalStatus;
        private boolean online;
        private BigDecimal totalEarnings;

        public DeliveryProfileResponse(Long id, Long userId, String name, String phone,
                                       String vehicleType, String vehicleNumber,
                                       ApprovalStatus approvalStatus, boolean online,
                                       BigDecimal totalEarnings) {
            this.id = id;
            this.userId = userId;
            this.name = name;
            this.phone = phone;
            this.vehicleType = vehicleType;
            this.vehicleNumber = vehicleNumber;
            this.approvalStatus = approvalStatus;
            this.online = online;
            this.totalEarnings = totalEarnings;
        }

        public static DeliveryProfileResponse from(DeliveryPartner dp) {
            return new DeliveryProfileResponse(
                    dp.getId(), dp.getUser().getId(), dp.getUser().getName(), dp.getUser().getPhone(),
                    dp.getVehicleType(), dp.getVehicleNumber(), dp.getApprovalStatus(),
                    dp.isOnline(), dp.getTotalEarnings());
        }

        public Long getId() { return id; }
        public Long getUserId() { return userId; }
        public String getName() { return name; }
        public String getPhone() { return phone; }
        public String getVehicleType() { return vehicleType; }
        public String getVehicleNumber() { return vehicleNumber; }
        public ApprovalStatus getApprovalStatus() { return approvalStatus; }
        public boolean isOnline() { return online; }
        public BigDecimal getTotalEarnings() { return totalEarnings; }
    }

    public static class DeliveryOrdersResponse {
        private List<OrderDtos.OrderResponse> activeOrders;
        private List<OrderDtos.OrderResponse> availableOrders;

        public DeliveryOrdersResponse(List<OrderDtos.OrderResponse> activeOrders,
                                      List<OrderDtos.OrderResponse> availableOrders) {
            this.activeOrders = activeOrders;
            this.availableOrders = availableOrders;
        }

        public List<OrderDtos.OrderResponse> getActiveOrders() { return activeOrders; }
        public List<OrderDtos.OrderResponse> getAvailableOrders() { return availableOrders; }
    }

    public static class DeliveryEarningsResponse {
        private BigDecimal totalEarnings;
        private boolean online;

        public DeliveryEarningsResponse(BigDecimal totalEarnings, boolean online) {
            this.totalEarnings = totalEarnings;
            this.online = online;
        }

        public BigDecimal getTotalEarnings() { return totalEarnings; }
        public boolean isOnline() { return online; }
    }
}
