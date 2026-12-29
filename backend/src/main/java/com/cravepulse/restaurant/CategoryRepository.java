package com.cravepulse.restaurant;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByRestaurantIdOrderBySortOrderAscIdAsc(Long restaurantId);
    Optional<Category> findByIdAndRestaurantId(Long id, Long restaurantId);
}
