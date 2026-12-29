package com.cravepulse;

import com.cravepulse.auth.AuthDtos;
import com.cravepulse.auth.JwtService;
import com.cravepulse.auth.User;
import com.cravepulse.auth.UserRepository;
import com.cravepulse.auth.UserRole;
import com.cravepulse.cart.CartDtos;
import com.cravepulse.order.OrderDtos;
import com.cravepulse.order.PaymentMethod;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FullLifecycleIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private JwtService jwtService;

    @Test
    void fullOrderDeliveryReviewAndAdminFlow() throws Exception {
        User customer = userRepository.findById(1L).orElseThrow();
        User owner = userRepository.findById(2L).orElseThrow();
        User partner = userRepository.findById(3L).orElseThrow();
        User admin = userRepository.findById(4L).orElseThrow();

        String custToken = jwtService.generateToken(customer);
        String ownerToken = jwtService.generateToken(owner);
        String partnerToken = jwtService.generateToken(partner);
        String adminToken = jwtService.generateToken(admin);

        // Customer adds item & places COD order
        CartDtos.AddCartItemRequest add = new CartDtos.AddCartItemRequest();
        add.setMenuItemId(2L);
        add.setQuantity(1);
        mockMvc.perform(post("/api/v1/cart/items")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(add)))
                .andExpect(status().isOk());

        OrderDtos.PlaceOrderRequest place = new OrderDtos.PlaceOrderRequest();
        place.setAddressId(1L);
        place.setPaymentMethod(PaymentMethod.COD);
        place.setIdempotencyKey("e2e-" + UUID.randomUUID());

        MvcResult orderRes = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(place)))
                .andExpect(status().isCreated())
                .andReturn();
        long orderId = objectMapper.readTree(orderRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Fetch delivery code as owning customer
        String deliveryCode = objectMapper.readTree(
                mockMvc.perform(get("/api/v1/orders/" + orderId)
                                .header("Authorization", "Bearer " + custToken))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString())
                .path("data").path("deliveryCode").asText();

        // Owner transitions: PLACED -> ACCEPTED -> PREPARING -> READY_FOR_PICKUP
        for (String next : new String[]{"ACCEPTED", "PREPARING", "READY_FOR_PICKUP"}) {
            mockMvc.perform(patch("/api/v1/owner/orders/" + orderId + "/status")
                            .header("Authorization", "Bearer " + ownerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"" + next + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value(next));
        }

        // Customer cannot cancel after ACCEPTED
        mockMvc.perform(post("/api/v1/orders/" + orderId + "/cancel")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isConflict());

        // Delivery partner accepts, picks up, fails wrong code, succeeds with real code
        mockMvc.perform(post("/api/v1/delivery/orders/" + orderId + "/accept")
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/delivery/orders/" + orderId + "/pickup")
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PICKED_UP"));

        mockMvc.perform(post("/api/v1/delivery/orders/" + orderId + "/deliver")
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deliveryCode\":\"0000\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/delivery/orders/" + orderId + "/deliver")
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deliveryCode\":\"" + deliveryCode + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DELIVERED"));

        // Customer submits review once; second review returns 409
        mockMvc.perform(post("/api/v1/orders/" + orderId + "/review")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"Hot and delicious!\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/orders/" + orderId + "/review")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4,\"comment\":\"Duplicate\"}"))
                .andExpect(status().isConflict());

        // Admin dashboard accessible only to ADMIN
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalRestaurants").value(5));
    }
}
