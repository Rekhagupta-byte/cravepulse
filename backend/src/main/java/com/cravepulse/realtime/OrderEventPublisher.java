package com.cravepulse.realtime;

import com.cravepulse.order.Order;
import com.cravepulse.order.OrderStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

@Service
public class OrderEventPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public OrderEventPublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void publishOrderUpdate(Order order) {
        Map<String, Object> payload = Map.of(
                "orderId", order.getId(),
                "status", order.getStatus().name(),
                "restaurantId", order.getRestaurant().getId(),
                "restaurantName", order.getRestaurant().getName(),
                "updatedAt", Instant.now().toString()
        );

        messagingTemplate.convertAndSend("/topic/orders/" + order.getId(), payload);
        messagingTemplate.convertAndSend("/topic/restaurants/" + order.getRestaurant().getId() + "/orders", payload);

        if (order.getStatus() == OrderStatus.READY_FOR_PICKUP && order.getDeliveryPartner() == null) {
            messagingTemplate.convertAndSend("/topic/delivery/ready", payload);
        }
    }
}
