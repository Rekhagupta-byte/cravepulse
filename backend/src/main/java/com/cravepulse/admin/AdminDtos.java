package com.cravepulse.admin;

import com.cravepulse.restaurant.ApprovalStatus;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public final class AdminDtos {

    private AdminDtos() {
    }

    public static class UserStatusRequest {
        @NotNull
        private Boolean active;

        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
    }

    public static class ApprovalRequest {
        @NotNull
        private ApprovalStatus status;

        public ApprovalStatus getStatus() { return status; }
        public void setStatus(ApprovalStatus status) { this.status = status; }
    }

    public static class AdminDashboardResponse {
        private long totalUsers;
        private long totalRestaurants;
        private long pendingRestaurants;
        private long pendingDeliveryPartners;
        private long totalOrders;
        private BigDecimal deliveredRevenue;

        public AdminDashboardResponse(long totalUsers, long totalRestaurants, long pendingRestaurants,
                                      long pendingDeliveryPartners, long totalOrders,
                                      BigDecimal deliveredRevenue) {
            this.totalUsers = totalUsers;
            this.totalRestaurants = totalRestaurants;
            this.pendingRestaurants = pendingRestaurants;
            this.pendingDeliveryPartners = pendingDeliveryPartners;
            this.totalOrders = totalOrders;
            this.deliveredRevenue = deliveredRevenue;
        }

        public long getTotalUsers() { return totalUsers; }
        public long getTotalRestaurants() { return totalRestaurants; }
        public long getPendingRestaurants() { return pendingRestaurants; }
        public long getPendingDeliveryPartners() { return pendingDeliveryPartners; }
        public long getTotalOrders() { return totalOrders; }
        public BigDecimal getDeliveredRevenue() { return deliveredRevenue; }
    }
}
