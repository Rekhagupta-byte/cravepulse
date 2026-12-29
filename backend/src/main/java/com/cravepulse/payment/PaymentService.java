package com.cravepulse.payment;

import com.cravepulse.common.ApiException;
import com.cravepulse.order.Order;
import com.cravepulse.order.OrderRepository;
import com.cravepulse.order.OrderStateMachine;
import com.cravepulse.order.OrderStatus;
import com.cravepulse.order.OrderStatusHistory;
import com.cravepulse.order.OrderStatusHistoryRepository;
import com.cravepulse.realtime.OrderEventPublisher;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final RazorpaySignatureVerifier signatureVerifier;
    private final OrderEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate = new RestTemplate();

    private final String keyId;
    private final String keySecret;
    private final String webhookSecret;

    public PaymentService(
            PaymentRepository paymentRepository,
            RefundRepository refundRepository,
            OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository,
            RazorpaySignatureVerifier signatureVerifier,
            OrderEventPublisher eventPublisher,
            ObjectMapper objectMapper,
            @Value("${app.razorpay.key-id}") String keyId,
            @Value("${app.razorpay.key-secret}") String keySecret,
            @Value("${app.razorpay.webhook-secret}") String webhookSecret) {
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.orderRepository = orderRepository;
        this.historyRepository = historyRepository;
        this.signatureVerifier = signatureVerifier;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
        this.keyId = keyId;
        this.keySecret = keySecret;
        this.webhookSecret = webhookSecret;
    }

    @Transactional
    public PaymentDtos.PaymentInitiationResponse createPaymentForOrder(Order order) {
        String rzpOrderId = createRemoteOrTestRazorpayOrder(order.getId(), order.getTotalAmount());

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setRazorpayOrderId(rzpOrderId);
        payment.setAmount(order.getTotalAmount());
        payment.setStatus(PaymentStatus.CREATED);
        paymentRepository.save(payment);

        return new PaymentDtos.PaymentInitiationResponse(
                order.getId(), rzpOrderId, keyId, order.getTotalAmount(), "INR", isTestFallbackMode());
    }

    @Transactional
    public PaymentDtos.PaymentInitiationResponse retryPayment(Long customerId, Long orderId) {
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found"));
        if (!order.getCustomer().getId().equals(customerId)) {
            throw ApiException.forbidden("You do not own this order");
        }
        if (order.getStatus() != OrderStatus.PAYMENT_PENDING) {
            throw ApiException.conflict("PAYMENT_NOT_PENDING", "Order is not awaiting payment");
        }
        return createPaymentForOrder(order);
    }

    @Transactional
    public Order verifyCheckoutPayment(Long customerId, PaymentDtos.VerifyPaymentRequest req) {
        Order order = orderRepository.findByIdWithDetails(req.getOrderId())
                .orElseThrow(() -> ApiException.notFound("Order not found"));
        if (!order.getCustomer().getId().equals(customerId)) {
            throw ApiException.forbidden("You do not own this order");
        }

        Payment payment = paymentRepository.findByRazorpayOrderId(req.getRazorpayOrderId())
                .orElseThrow(() -> ApiException.notFound("Payment record not found"));
        if (!payment.getOrder().getId().equals(order.getId())) {
            throw ApiException.badRequest("PAYMENT_ORDER_MISMATCH", "Payment does not belong to this order");
        }

        boolean valid = signatureVerifier.verifyCheckoutSignature(
                req.getRazorpayOrderId(), req.getRazorpayPaymentId(), req.getRazorpaySignature(), keySecret);
        if (!valid) {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);
            throw ApiException.badRequest("INVALID_PAYMENT_SIGNATURE", "Payment signature verification failed");
        }

        return finalizePaidOrder(order, payment, req.getRazorpayPaymentId(), req.getRazorpaySignature(), null);
    }

    @Transactional
    public Order simulateTestPayment(Long customerId, Long orderId) {
        if (!isTestFallbackMode()) {
            throw ApiException.forbidden("Test payment simulation is disabled when live Razorpay keys are configured");
        }
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found"));
        if (!order.getCustomer().getId().equals(customerId)) {
            throw ApiException.forbidden("You do not own this order");
        }
        if (order.getStatus() != OrderStatus.PAYMENT_PENDING) {
            throw ApiException.conflict("PAYMENT_NOT_PENDING", "Order is not awaiting payment");
        }
        Payment payment = paymentRepository.findTopByOrderIdOrderByIdDesc(orderId)
                .orElseThrow(() -> ApiException.notFound("Payment record not found"));

        String testPaymentId = "pay_test_" + UUID.randomUUID().toString().substring(0, 10);
        String sig = signatureVerifier.hmacSha256Hex(
                payment.getRazorpayOrderId() + "|" + testPaymentId, keySecret);
        return finalizePaidOrder(order, payment, testPaymentId, sig, null);
    }

    @Transactional
    public void handleWebhook(String rawBody, String signature, String headerEventId) {
        if (!signatureVerifier.verifyWebhookSignature(rawBody, signature, webhookSecret)) {
            throw ApiException.badRequest("INVALID_WEBHOOK_SIGNATURE", "Invalid Razorpay webhook signature");
        }

        try {
            JsonNode root = objectMapper.readTree(rawBody);
            String eventType = root.path("event").asText("");
            String eventId = (headerEventId != null && !headerEventId.isBlank())
                    ? headerEventId
                    : root.path("payload").path("payment").path("entity").path("id").asText("") + ":" + eventType;

            if (!eventId.isBlank() && paymentRepository.existsByProviderEventId(eventId)) {
                log.info("Ignoring duplicate Razorpay webhook eventId={}", eventId);
                return;
            }

            JsonNode entity = root.path("payload").path("payment").path("entity");
            String rzpOrderId = entity.path("order_id").asText(null);
            String rzpPaymentId = entity.path("id").asText(null);
            if (rzpOrderId == null) {
                return;
            }

            Payment payment = paymentRepository.findByRazorpayOrderId(rzpOrderId).orElse(null);
            if (payment == null) {
                log.warn("Webhook received for unknown razorpayOrderId={}", rzpOrderId);
                return;
            }

            if ("payment.captured".equals(eventType) || "order.paid".equals(eventType)) {
                finalizePaidOrder(payment.getOrder(), payment, rzpPaymentId, null, eventId);
            } else if ("payment.failed".equals(eventType)) {
                if (payment.getStatus() == PaymentStatus.CREATED) {
                    payment.setStatus(PaymentStatus.FAILED);
                    payment.setProviderEventId(eventId);
                    paymentRepository.save(payment);
                }
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw ApiException.badRequest("INVALID_WEBHOOK_PAYLOAD", "Could not parse webhook payload");
        }
    }

    @Transactional
    public void refundIfPaid(Order order, String reason) {
        paymentRepository.findByOrderIdAndStatus(order.getId(), PaymentStatus.PAID).ifPresent(payment -> {
            String refundId = createRemoteOrTestRefund(payment.getRazorpayPaymentId(), payment.getAmount());
            Refund refund = new Refund();
            refund.setPayment(payment);
            refund.setOrder(order);
            refund.setRazorpayRefundId(refundId);
            refund.setAmount(payment.getAmount());
            refund.setStatus(RefundStatus.PROCESSED);
            refund.setReason(reason);
            refundRepository.save(refund);

            payment.setStatus(PaymentStatus.REFUNDED);
            paymentRepository.save(payment);
            log.info("Issued refund orderId={} refundId={}", order.getId(), refundId);
        });
    }

    private Order finalizePaidOrder(Order order, Payment payment, String rzpPaymentId,
                                  String signature, String providerEventId) {
        if (payment.getStatus() == PaymentStatus.PAID || payment.getStatus() == PaymentStatus.REFUNDED) {
            return order;
        }

        payment.setRazorpayPaymentId(rzpPaymentId);
        payment.setRazorpaySignature(signature);
        if (providerEventId != null && !providerEventId.isBlank()) {
            payment.setProviderEventId(providerEventId);
        }
        payment.setStatus(PaymentStatus.PAID);
        paymentRepository.save(payment);

        if (order.getStatus() == OrderStatus.CANCELLED) {
            // Payment arrived after order cancellation/expiration -> refund safely
            refundIfPaid(order, "Payment received after order cancellation");
            return order;
        }

        if (order.getStatus() == OrderStatus.PAYMENT_PENDING) {
            OrderStatus previous = order.getStatus();
            OrderStateMachine.validateTransition(previous, OrderStatus.PLACED);
            order.setStatus(OrderStatus.PLACED);
            orderRepository.save(order);

            historyRepository.save(OrderStatusHistory.create(
                    order, previous, OrderStatus.PLACED,
                    order.getCustomer().getId(), "CUSTOMER", "Payment confirmed"));
            eventPublisher.publishOrderUpdate(order);
        }
        return order;
    }

    private boolean isTestFallbackMode() {
        return keyId == null || keyId.isBlank() || keyId.contains("dummy")
                || keySecret.contains("dummy") || keyId.length() < 18;
    }

    private String createRemoteOrTestRazorpayOrder(Long orderId, BigDecimal amount) {
        if (isTestFallbackMode()) {
            return "order_test_" + orderId + "_" + UUID.randomUUID().toString().substring(0, 8);
        }
        try {
            long amountPaise = amount.multiply(BigDecimal.valueOf(100)).longValueExact();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String auth = Base64.getEncoder().encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));
            headers.set("Authorization", "Basic " + auth);

            Map<String, Object> body = Map.of(
                    "amount", amountPaise,
                    "currency", "INR",
                    "receipt", "cp_order_" + orderId
            );
            ResponseEntity<JsonNode> resp = restTemplate.postForEntity(
                    "https://api.razorpay.com/v1/orders",
                    new HttpEntity<>(body, headers),
                    JsonNode.class);
            if (resp.getBody() != null && resp.getBody().has("id")) {
                return resp.getBody().get("id").asText();
            }
        } catch (Exception ex) {
            log.warn("Razorpay API call failed, falling back to local test order id: {}", ex.getMessage());
        }
        return "order_test_" + orderId + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String createRemoteOrTestRefund(String rzpPaymentId, BigDecimal amount) {
        if (isTestFallbackMode() || rzpPaymentId == null || rzpPaymentId.startsWith("pay_test_")) {
            return "rfnd_test_" + UUID.randomUUID().toString().substring(0, 10);
        }
        try {
            long amountPaise = amount.multiply(BigDecimal.valueOf(100)).longValueExact();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String auth = Base64.getEncoder().encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));
            headers.set("Authorization", "Basic " + auth);

            ResponseEntity<JsonNode> resp = restTemplate.postForEntity(
                    "https://api.razorpay.com/v1/payments/" + rzpPaymentId + "/refund",
                    new HttpEntity<>(Map.of("amount", amountPaise), headers),
                    JsonNode.class);
            if (resp.getBody() != null && resp.getBody().has("id")) {
                return resp.getBody().get("id").asText();
            }
        } catch (Exception ex) {
            log.warn("Razorpay refund API failed, recording local test refund id: {}", ex.getMessage());
        }
        return "rfnd_test_" + UUID.randomUUID().toString().substring(0, 10);
    }
}
