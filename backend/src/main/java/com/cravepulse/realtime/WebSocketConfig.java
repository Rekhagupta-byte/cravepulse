package com.cravepulse.realtime;

import com.cravepulse.auth.JwtService;
import com.cravepulse.auth.User;
import com.cravepulse.auth.UserPrincipal;
import com.cravepulse.auth.UserRepository;
import com.cravepulse.auth.UserRole;
import com.cravepulse.order.Order;
import com.cravepulse.order.OrderRepository;
import com.cravepulse.restaurant.RestaurantRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    private final String frontendUrl;

    public WebSocketConfig(
            JwtService jwtService,
            UserRepository userRepository,
            OrderRepository orderRepository,
            RestaurantRepository restaurantRepository,
            @Value("${app.frontend-url}") String frontendUrl) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOrigins(frontendUrl)
                .withSockJS();
        registry.addEndpoint("/ws")
                .setAllowedOrigins(frontendUrl);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor == null) {
                    return message;
                }

                if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                    String authHeader = accessor.getFirstNativeHeader("Authorization");
                    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                        throw new AccessDeniedException("Missing WebSocket authorization token");
                    }
                    Long userId = jwtService.extractUserId(authHeader.substring(7));
                    User user = userRepository.findById(userId)
                            .filter(User::isActive)
                            .orElseThrow(() -> new AccessDeniedException("Invalid or blocked user"));
                    UserPrincipal principal = new UserPrincipal(user);
                    accessor.setUser(new UsernamePasswordAuthenticationToken(
                            principal, null, principal.getAuthorities()));
                } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
                    authorizeSubscription(accessor);
                }
                return message;
            }
        });
    }

    private void authorizeSubscription(StompHeaderAccessor accessor) {
        if (!(accessor.getUser() instanceof UsernamePasswordAuthenticationToken auth)
                || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Unauthenticated WebSocket subscription");
        }
        String destination = accessor.getDestination();
        if (destination == null) {
            throw new AccessDeniedException("Missing subscription destination");
        }

        if (destination.startsWith("/topic/orders/")) {
            Long orderId = Long.parseLong(destination.substring("/topic/orders/".length()));
            Order order = orderRepository.findByIdWithDetails(orderId)
                    .orElseThrow(() -> new AccessDeniedException("Order not found"));
            boolean allowed = order.getCustomer().getId().equals(principal.getId())
                    || order.getRestaurant().getOwner().getId().equals(principal.getId())
                    || (order.getDeliveryPartner() != null
                        && order.getDeliveryPartner().getUser().getId().equals(principal.getId()))
                    || principal.getRole() == UserRole.ADMIN;
            if (!allowed) {
                throw new AccessDeniedException("Not authorized to subscribe to this order");
            }
        } else if (destination.startsWith("/topic/restaurants/") && destination.endsWith("/orders")) {
            String rawId = destination.substring("/topic/restaurants/".length(),
                    destination.length() - "/orders".length());
            Long restaurantId = Long.parseLong(rawId);
            boolean isOwner = restaurantRepository.findByIdAndOwnerId(restaurantId, principal.getId()).isPresent();
            if (!isOwner && principal.getRole() != UserRole.ADMIN) {
                throw new AccessDeniedException("Not authorized to subscribe to this restaurant");
            }
        } else if ("/topic/delivery/ready".equals(destination)) {
            if (principal.getRole() != UserRole.DELIVERY_PARTNER && principal.getRole() != UserRole.ADMIN) {
                throw new AccessDeniedException("Only delivery partners can subscribe to ready orders");
            }
        } else {
            throw new AccessDeniedException("Unknown subscription topic");
        }
    }
}
