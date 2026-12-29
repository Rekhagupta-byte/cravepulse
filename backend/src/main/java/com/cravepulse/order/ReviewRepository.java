package com.cravepulse.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    boolean existsByOrderId(Long orderId);

    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM Review r WHERE r.restaurant.id = :restaurantId")
    BigDecimal averageRatingForRestaurant(@Param("restaurantId") Long restaurantId);

    long countByRestaurantId(Long restaurantId);
}
