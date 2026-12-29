package com.cravepulse;

import com.cravepulse.auth.User;
import com.cravepulse.auth.UserRepository;
import com.cravepulse.auth.UserRole;
import com.cravepulse.delivery.DeliveryPartner;
import com.cravepulse.delivery.DeliveryPartnerRepository;
import com.cravepulse.delivery.DeliveryService;
import com.cravepulse.order.Order;
import com.cravepulse.order.OrderRepository;
import com.cravepulse.order.OrderStatus;
import com.cravepulse.order.PaymentMethod;
import com.cravepulse.restaurant.ApprovalStatus;
import com.cravepulse.restaurant.Restaurant;
import com.cravepulse.restaurant.RestaurantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ConcurrentDeliveryTest {

    @Autowired private DeliveryService deliveryService;
    @Autowired private DeliveryPartnerRepository partnerRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RestaurantRepository restaurantRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void parallelAcceptAllowsExactlyOneDeliveryPartner() throws Exception {
        User customer = userRepository.findById(1L).orElseThrow();
        Restaurant restaurant = restaurantRepository.findById(1L).orElseThrow();

        Order order = new Order();
        order.setCustomer(customer);
        order.setRestaurant(restaurant);
        order.setStatus(OrderStatus.READY_FOR_PICKUP);
        order.setPaymentMethod(PaymentMethod.COD);
        order.setSubtotalAmount(new BigDecimal("200.00"));
        order.setDeliveryFee(new BigDecimal("30.00"));
        order.setTaxAmount(new BigDecimal("10.00"));
        order.setTotalAmount(new BigDecimal("240.00"));
        order.setDeliveryName("Test");
        order.setDeliveryPhone("9999999999");
        order.setDeliveryLine1("10 MG Rd");
        order.setDeliveryCity("Bengaluru");
        order.setDeliveryState("KA");
        order.setDeliveryPostalCode("560001");
        order.setDeliveryCode("4321");
        order.setIdempotencyKey("conc-" + UUID.randomUUID());
        Order savedOrder = orderRepository.save(order);

        User partnerUser1 = createPartnerUser("dp1_" + UUID.randomUUID() + "@test.com");
        User partnerUser2 = createPartnerUser("dp2_" + UUID.randomUUID() + "@test.com");

        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);

        Callable<Boolean> task1 = () -> {
            readyLatch.countDown();
            startLatch.await();
            try {
                deliveryService.acceptOrder(partnerUser1.getId(), savedOrder.getId());
                return true;
            } catch (Exception ex) {
                return false;
            }
        };
        Callable<Boolean> task2 = () -> {
            readyLatch.countDown();
            startLatch.await();
            try {
                deliveryService.acceptOrder(partnerUser2.getId(), savedOrder.getId());
                return true;
            } catch (Exception ex) {
                return false;
            }
        };

        Future<Boolean> f1 = pool.submit(task1);
        Future<Boolean> f2 = pool.submit(task2);
        readyLatch.await();
        startLatch.countDown();

        List<Boolean> results = List.of(f1.get(), f2.get());
        pool.shutdown();

        long successCount = results.stream().filter(Boolean::booleanValue).count();
        assertThat(successCount).isEqualTo(1);
    }

    private User createPartnerUser(String email) {
        User u = new User();
        u.setName("Partner");
        u.setEmail(email);
        u.setPhone("9876500099");
        u.setPasswordHash(passwordEncoder.encode("Pass1234"));
        u.setRole(UserRole.DELIVERY_PARTNER);
        u.setActive(true);
        User saved = userRepository.save(u);

        DeliveryPartner dp = new DeliveryPartner();
        dp.setUser(saved);
        dp.setApprovalStatus(ApprovalStatus.APPROVED);
        dp.setOnline(true);
        partnerRepository.save(dp);
        return saved;
    }
}
