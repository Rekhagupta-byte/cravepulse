package com.cravepulse.order;

import com.cravepulse.realtime.OrderEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class OrderExpirationJob {

    private static final Logger log = LoggerFactory.getLogger(OrderExpirationJob.class);

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final OrderEventPublisher eventPublisher;

    public OrderExpirationJob(
            OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository,
            OrderEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.historyRepository = historyRepository;
        this.eventPublisher = eventPublisher;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void expireUnpaidOrders() {
        Instant cutoff = Instant.now().minus(15, ChronoUnit.MINUTES);
        List<Order> expired = orderRepository.findExpiredPaymentPending(cutoff);
        for (Order order : expired) {
            OrderStateMachine.validateTransition(OrderStatus.PAYMENT_PENDING, OrderStatus.CANCELLED);
            order.setStatus(OrderStatus.CANCELLED);
            order.setCancellationReason("Payment expired after 15 minutes");
            orderRepository.save(order);
            historyRepository.save(OrderStatusHistory.create(
                    order, OrderStatus.PAYMENT_PENDING, OrderStatus.CANCELLED,
                    null, "SYSTEM", "Unpaid order expired"));
            eventPublisher.publishOrderUpdate(order);
            log.info("Expired unpaid orderId={}", order.getId());
        }
    }
}
