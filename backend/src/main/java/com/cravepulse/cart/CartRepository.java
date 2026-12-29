package com.cravepulse.cart;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart, Long> {

    @Query("""
            SELECT DISTINCT c FROM Cart c
            LEFT JOIN FETCH c.restaurant
            LEFT JOIN FETCH c.items ci
            LEFT JOIN FETCH ci.menuItem
            WHERE c.customer.id = :customerId
            """)
    Optional<Cart> findByCustomerIdWithItems(@Param("customerId") Long customerId);

    Optional<Cart> findByCustomerId(Long customerId);
}
