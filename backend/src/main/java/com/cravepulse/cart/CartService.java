package com.cravepulse.cart;

import com.cravepulse.auth.User;
import com.cravepulse.auth.UserRepository;
import com.cravepulse.common.ApiException;
import com.cravepulse.restaurant.ApprovalStatus;
import com.cravepulse.restaurant.MenuItem;
import com.cravepulse.restaurant.MenuItemRepository;
import com.cravepulse.restaurant.Restaurant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final MenuItemRepository menuItemRepository;
    private final UserRepository userRepository;

    public CartService(CartRepository cartRepository,
                       MenuItemRepository menuItemRepository,
                       UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.menuItemRepository = menuItemRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public CartDtos.CartResponse getCart(Long customerId) {
        return cartRepository.findByCustomerIdWithItems(customerId)
                .map(this::toResponse)
                .orElseGet(CartDtos.CartResponse::empty);
    }

    @Transactional
    public CartDtos.CartResponse addItem(Long customerId, CartDtos.AddCartItemRequest req) {
        MenuItem menuItem = menuItemRepository.findById(req.getMenuItemId())
                .orElseThrow(() -> ApiException.notFound("Menu item not found"));

        Restaurant restaurant = menuItem.getRestaurant();
        if (restaurant.getApprovalStatus() != ApprovalStatus.APPROVED || !restaurant.isOpen()) {
            throw ApiException.conflict("RESTAURANT_UNAVAILABLE", "Restaurant is currently closed or unavailable");
        }
        if (!menuItem.isAvailable()) {
            throw ApiException.conflict("ITEM_UNAVAILABLE", "This menu item is currently unavailable");
        }

        Cart cart = cartRepository.findByCustomerIdWithItems(customerId).orElse(null);
        if (cart != null && !cart.getRestaurant().getId().equals(restaurant.getId())) {
            if (!req.isClearExisting()) {
                throw ApiException.conflict("CART_RESTAURANT_MISMATCH",
                        "Your cart contains items from " + cart.getRestaurant().getName()
                                + ". Clear existing cart to add items from " + restaurant.getName() + "?");
            }
            cartRepository.delete(cart);
            cartRepository.flush();
            cart = null;
        }

        if (cart == null) {
            User customer = userRepository.findById(customerId)
                    .orElseThrow(() -> ApiException.notFound("Customer not found"));
            cart = new Cart();
            cart.setCustomer(customer);
            cart.setRestaurant(restaurant);
        }

        CartItem existing = cart.getItems().stream()
                .filter(ci -> ci.getMenuItem().getId().equals(menuItem.getId()))
                .findFirst()
                .orElse(null);

        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + req.getQuantity());
        } else {
            CartItem item = new CartItem();
            item.setCart(cart);
            item.setMenuItem(menuItem);
            item.setQuantity(req.getQuantity());
            cart.getItems().add(item);
        }

        Cart saved = cartRepository.save(cart);
        return toResponse(saved);
    }

    @Transactional
    public CartDtos.CartResponse updateItem(Long customerId, Long cartItemId, CartDtos.UpdateCartItemRequest req) {
        Cart cart = cartRepository.findByCustomerIdWithItems(customerId)
                .orElseThrow(() -> ApiException.notFound("Cart is empty"));

        CartItem item = cart.getItems().stream()
                .filter(ci -> ci.getId().equals(cartItemId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Cart item not found"));

        item.setQuantity(req.getQuantity());
        return toResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartDtos.CartResponse removeItem(Long customerId, Long cartItemId) {
        Cart cart = cartRepository.findByCustomerIdWithItems(customerId)
                .orElseThrow(() -> ApiException.notFound("Cart is empty"));

        boolean removed = cart.getItems().removeIf(ci -> ci.getId().equals(cartItemId));
        if (!removed) {
            throw ApiException.notFound("Cart item not found");
        }

        if (cart.getItems().isEmpty()) {
            cartRepository.delete(cart);
            return CartDtos.CartResponse.empty();
        }
        return toResponse(cartRepository.save(cart));
    }

    @Transactional
    public void clearCart(Long customerId) {
        cartRepository.findByCustomerId(customerId).ifPresent(cartRepository::delete);
    }

    private CartDtos.CartResponse toResponse(Cart cart) {
        List<CartDtos.CartItemResponse> itemResponses = cart.getItems().stream()
                .map(ci -> {
                    MenuItem m = ci.getMenuItem();
                    BigDecimal lineTotal = m.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity()));
                    return new CartDtos.CartItemResponse(
                            ci.getId(), m.getId(), m.getName(), m.getPrice(),
                            ci.getQuantity(), lineTotal, m.isVeg(), m.isAvailable()
                    );
                })
                .toList();

        BigDecimal subtotal = itemResponses.stream()
                .map(CartDtos.CartItemResponse::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartDtos.CartResponse(
                cart.getRestaurant().getId(),
                cart.getRestaurant().getName(),
                itemResponses,
                subtotal
        );
    }
}
