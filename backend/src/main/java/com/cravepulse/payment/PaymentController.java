package com.cravepulse.payment;

import com.cravepulse.auth.UserPrincipal;
import com.cravepulse.common.ApiResponse;
import com.cravepulse.order.Order;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<Map<String, Object>>> verify(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody PaymentDtos.VerifyPaymentRequest request) {
        Order order = paymentService.verifyCheckoutPayment(principal.getId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Payment verified",
                Map.of("orderId", order.getId(), "status", order.getStatus().name())));
    }

    @PostMapping("/retry/{orderId}")
    public ResponseEntity<ApiResponse<PaymentDtos.PaymentInitiationResponse>> retry(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.ok("Payment re-initiated",
                paymentService.retryPayment(principal.getId(), orderId)));
    }

    @PostMapping("/test-simulate/{orderId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> testSimulate(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long orderId) {
        Order order = paymentService.simulateTestPayment(principal.getId(), orderId);
        return ResponseEntity.ok(ApiResponse.ok("Test payment completed",
                Map.of("orderId", order.getId(), "status", order.getStatus().name())));
    }

    @PostMapping("/webhook")
    public ResponseEntity<ApiResponse<Void>> webhook(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId) {
        paymentService.handleWebhook(rawBody, signature, eventId);
        return ResponseEntity.ok(ApiResponse.ok("Webhook processed", null));
    }
}
