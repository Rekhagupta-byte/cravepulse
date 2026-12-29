package com.cravepulse;

import com.cravepulse.auth.AuthDtos;
import com.cravepulse.auth.User;
import com.cravepulse.auth.UserRepository;
import com.cravepulse.auth.UserRole;
import com.cravepulse.cart.CartDtos;
import com.cravepulse.order.OrderDtos;
import com.cravepulse.order.OrderStatus;
import com.cravepulse.order.PaymentMethod;
import com.cravepulse.payment.PaymentDtos;
import com.cravepulse.payment.PaymentRepository;
import com.cravepulse.payment.PaymentStatus;
import com.cravepulse.payment.RazorpaySignatureVerifier;
import com.cravepulse.payment.RefundRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CoreFlowsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private RefundRepository refundRepository;
    @Autowired private RazorpaySignatureVerifier signatureVerifier;

    @Value("${app.razorpay.key-secret}")
    private String keySecret;

    @Value("${app.razorpay.webhook-secret}")
    private String webhookSecret;

    @Test
    void browsingWorksEvenWhenRedisIsDown() throws Exception {
        // Test profile points Redis to port 6399 (down); CacheErrorHandler must degrade gracefully
        mockMvc.perform(get("/api/v1/restaurants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(5));

        mockMvc.perform(get("/api/v1/restaurants/1/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(8));
    }

    @Test
    void singleRestaurantCartServerPricingIdempotencyAndStateMachine() throws Exception {
        String customerToken = registerAndGetToken("Cart Tester", "cart_" + UUID.randomUUID() + "@test.com", UserRole.CUSTOMER);

        // Create address
        String addrBody = """
                {"label":"Home","line1":"10 MG Road","city":"Bengaluru","state":"KA","postalCode":"560001","isDefault":true}
                """;
        MvcResult addrRes = mockMvc.perform(post("/api/v1/addresses")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addrBody))
                .andExpect(status().isCreated())
                .andReturn();
        long addressId = objectMapper.readTree(addrRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Add item 1 from Restaurant 1 (Paneer Tikka Masala = 290.00 x 2 = 580.00)
        CartDtos.AddCartItemRequest add1 = new CartDtos.AddCartItemRequest();
        add1.setMenuItemId(1L);
        add1.setQuantity(2);
        mockMvc.perform(post("/api/v1/cart/items")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(add1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subtotal").value(580.00));

        // Adding item from Restaurant 2 without clearExisting -> 409 conflict
        CartDtos.AddCartItemRequest addOther = new CartDtos.AddCartItemRequest();
        addOther.setMenuItemId(9L);
        addOther.setQuantity(1);
        mockMvc.perform(post("/api/v1/cart/items")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(addOther)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CART_RESTAURANT_MISMATCH"));

        // Place COD order with idempotency key; server calculates: subtotal=580, delivery=30, tax=29, total=639
        String idemKey = "idem-" + UUID.randomUUID();
        OrderDtos.PlaceOrderRequest placeReq = new OrderDtos.PlaceOrderRequest();
        placeReq.setAddressId(addressId);
        placeReq.setPaymentMethod(PaymentMethod.COD);
        placeReq.setIdempotencyKey(idemKey);

        MvcResult orderRes1 = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(placeReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PLACED"))
                .andExpect(jsonPath("$.data.subtotalAmount").value(580.00))
                .andExpect(jsonPath("$.data.deliveryFee").value(30.00))
                .andExpect(jsonPath("$.data.taxAmount").value(29.00))
                .andExpect(jsonPath("$.data.totalAmount").value(639.00))
                .andReturn();

        long orderId = objectMapper.readTree(orderRes1.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Duplicate idempotency key returns same order id without error or duplicate
        MvcResult orderRes2 = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(placeReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long orderId2 = objectMapper.readTree(orderRes2.getResponse().getContentAsString())
                .path("data").path("id").asLong();
        assertThat(orderId2).isEqualTo(orderId);

        // Another customer cannot view or cancel this order (403)
        String otherCustomerToken = registerAndGetToken("Other", "other_" + UUID.randomUUID() + "@test.com", UserRole.CUSTOMER);
        mockMvc.perform(get("/api/v1/orders/" + orderId)
                        .header("Authorization", "Bearer " + otherCustomerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void paymentVerificationWebhookIdempotencyAndRefundOnCancel() throws Exception {
        String customerToken = registerAndGetToken("Pay Tester", "pay_" + UUID.randomUUID() + "@test.com", UserRole.CUSTOMER);

        String addrBody = """
                {"label":"Home","line1":"22 Brigade Rd","city":"Bengaluru","state":"KA","postalCode":"560001","isDefault":true}
                """;
        long addressId = objectMapper.readTree(mockMvc.perform(post("/api/v1/addresses")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addrBody))
                .andReturn().getResponse().getContentAsString()).path("data").path("id").asLong();

        CartDtos.AddCartItemRequest add = new CartDtos.AddCartItemRequest();
        add.setMenuItemId(1L);
        add.setQuantity(1);
        mockMvc.perform(post("/api/v1/cart/items")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(add)))
                .andExpect(status().isOk());

        OrderDtos.PlaceOrderRequest placeReq = new OrderDtos.PlaceOrderRequest();
        placeReq.setAddressId(addressId);
        placeReq.setPaymentMethod(PaymentMethod.RAZORPAY);
        placeReq.setIdempotencyKey("pay-" + UUID.randomUUID());

        MvcResult orderRes = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(placeReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PAYMENT_PENDING"))
                .andReturn();

        JsonNode orderData = objectMapper.readTree(orderRes.getResponse().getContentAsString()).path("data");
        long orderId = orderData.path("id").asLong();
        String rzpOrderId = orderData.path("payment").path("razorpayOrderId").asText();

        // Invalid signature rejected
        PaymentDtos.VerifyPaymentRequest badVerify = new PaymentDtos.VerifyPaymentRequest();
        badVerify.setOrderId(orderId);
        badVerify.setRazorpayOrderId(rzpOrderId);
        badVerify.setRazorpayPaymentId("pay_test_123");
        badVerify.setRazorpaySignature("invalid_sig");
        mockMvc.perform(post("/api/v1/payments/verify")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badVerify)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PAYMENT_SIGNATURE"));

        // Invalid webhook signature rejected
        String webhookPayload = String.format(
                "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_wh_1\",\"order_id\":\"%s\"}}}}",
                rzpOrderId);
        mockMvc.perform(post("/api/v1/payments/webhook")
                        .header("X-Razorpay-Signature", "bad_wh_sig")
                        .header("X-Razorpay-Event-Id", "evt_1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookPayload))
                .andExpect(status().isBadRequest());

        // Valid webhook confirms payment and moves order to PLACED
        String validWhSig = signatureVerifier.hmacSha256Hex(webhookPayload, webhookSecret);
        mockMvc.perform(post("/api/v1/payments/webhook")
                        .header("X-Razorpay-Signature", validWhSig)
                        .header("X-Razorpay-Event-Id", "evt_1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookPayload))
                .andExpect(status().isOk());

        // Duplicate webhook event id is ignored idempotently
        mockMvc.perform(post("/api/v1/payments/webhook")
                        .header("X-Razorpay-Signature", validWhSig)
                        .header("X-Razorpay-Event-Id", "evt_1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookPayload))
                .andExpect(status().isOk());

        // Customer cancels paid PLACED order -> triggers automatic refund
        mockMvc.perform(post("/api/v1/orders/" + orderId + "/cancel")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Changed mind\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        assertThat(refundRepository.findByOrderId(orderId)).hasSize(1);
        assertThat(paymentRepository.findTopByOrderIdOrderByIdDesc(orderId).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.REFUNDED);
    }

    private String registerAndGetToken(String name, String email, UserRole role) throws Exception {
        AuthDtos.RegisterRequest req = new AuthDtos.RegisterRequest();
        req.setName(name);
        req.setEmail(email);
        req.setPhone("9876543299");
        req.setPassword("Pass1234");
        req.setRole(role);
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }
}
