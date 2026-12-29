package com.cravepulse.restaurant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    @Query("""
            SELECT m FROM MenuItem m
            JOIN FETCH m.category c
            WHERE m.restaurant.id = :restaurantId
            ORDER BY c.sortOrder ASC, m.id ASC
            """)
    List<MenuItem> findByRestaurantIdWithCategory(@Param("restaurantId") Long restaurantId);

    Optional<MenuItem> findByIdAndRestaurantId(Long id, Long restaurantId);

    boolean existsByCategoryId(Long categoryId);
}
