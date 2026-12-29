package com.cravepulse.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    public static class PaymentInitiationResponse {
        private Long orderId;
        private String razorpayOrderId;
        private String razorpayKeyId;
        private BigDecimal amount;
        private String currency;
        private boolean testFallbackMode;

        public PaymentInitiationResponse(Long orderId, String razorpayOrderId, String razorpayKeyId,
                                         BigDecimal amount, String currency, boolean testFallbackMode) {
            this.orderId = orderId;
            this.razorpayOrderId = razorpayOrderId;
            this.razorpayKeyId = razorpayKeyId;
            this.amount = amount;
            this.currency = currency;
            this.testFallbackMode = testFallbackMode;
        }

        public Long getOrderId() { return orderId; }
        public String getRazorpayOrderId() { return razorpayOrderId; }
        public String getRazorpayKeyId() { return razorpayKeyId; }
        public BigDecimal getAmount() { return amount; }
        public String getCurrency() { return currency; }
        public boolean isTestFallbackMode() { return testFallbackMode; }
    }

    public static class VerifyPaymentRequest {
        @NotNull
        private Long orderId;
        @NotBlank
        private String razorpayOrderId;
        @NotBlank
        private String razorpayPaymentId;
        @NotBlank
        private String razorpaySignature;

        public Long getOrderId() { return orderId; }
        public void setOrderId(Long orderId) { this.orderId = orderId; }
        public String getRazorpayOrderId() { return razorpayOrderId; }
        public void setRazorpayOrderId(String razorpayOrderId) { this.razorpayOrderId = razorpayOrderId; }
        public String getRazorpayPaymentId() { return razorpayPaymentId; }
        public void setRazorpayPaymentId(String razorpayPaymentId) { this.razorpayPaymentId = razorpayPaymentId; }
        public String getRazorpaySignature() { return razorpaySignature; }
        public void setRazorpaySignature(String razorpaySignature) { this.razorpaySignature = razorpaySignature; }
    }
}
