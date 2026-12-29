package com.cravepulse.order;

import com.cravepulse.delivery.DeliveryPartner;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);

    @Query("""
            SELECT o FROM Order o
            JOIN FETCH o.restaurant
            LEFT JOIN FETCH o.items
            WHERE o.id = :id
            """)
    Optional<Order> findByIdWithDetails(@Param("id") Long id);

    @Query(value = "SELECT o FROM Order o JOIN FETCH o.restaurant WHERE o.customer.id = :customerId ORDER BY o.createdAt DESC",
           countQuery = "SELECT COUNT(o) FROM Order o WHERE o.customer.id = :customerId")
    Page<Order> findByCustomerIdOrderByCreatedAtDesc(@Param("customerId") Long customerId, Pageable pageable);

    @Query(value = """
            SELECT o FROM Order o
            JOIN FETCH o.restaurant r
            JOIN FETCH o.customer
            WHERE r.owner.id = :ownerId
              AND (:status IS NULL OR o.status = :status)
            ORDER BY o.createdAt DESC
            """,
           countQuery = """
            SELECT COUNT(o) FROM Order o
            WHERE o.restaurant.owner.id = :ownerId
              AND (:status IS NULL OR o.status = :status)
            """)
    Page<Order> findByOwnerIdAndStatus(@Param("ownerId") Long ownerId,
                                       @Param("status") OrderStatus status,
                                       Pageable pageable);

    @Query("""
            SELECT o FROM Order o
            JOIN FETCH o.restaurant
            WHERE o.status = 'READY_FOR_PICKUP' AND o.deliveryPartner IS NULL
            ORDER BY o.createdAt ASC
            """)
    List<Order> findAvailableForDelivery();

    @Query("""
            SELECT o FROM Order o
            JOIN FETCH o.restaurant
            WHERE o.deliveryPartner.id = :partnerId
              AND o.status IN ('READY_FOR_PICKUP', 'PICKED_UP')
            ORDER BY o.createdAt DESC
            """)
    List<Order> findActiveByPartnerId(@Param("partnerId") Long partnerId);

    @Query("""
            SELECT COUNT(o) FROM Order o
            WHERE o.deliveryPartner.id = :partnerId
              AND o.status IN ('READY_FOR_PICKUP', 'PICKED_UP')
            """)
    long countActiveByPartnerId(@Param("partnerId") Long partnerId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Order o
            SET o.deliveryPartner = :partner, o.version = o.version + 1
            WHERE o.id = :orderId
              AND o.status = 'READY_FOR_PICKUP'
              AND o.deliveryPartner IS NULL
            """)
    int assignDeliveryPartnerAtomically(@Param("orderId") Long orderId,
                                        @Param("partner") DeliveryPartner partner);

    @Query("SELECT o FROM Order o WHERE o.status = 'PAYMENT_PENDING' AND o.createdAt < :cutoff")
    List<Order> findExpiredPaymentPending(@Param("cutoff") Instant cutoff);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.restaurant.owner.id = :ownerId AND o.status = 'DELIVERED'")
    BigDecimal sumDeliveredRevenueByOwner(@Param("ownerId") Long ownerId);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.restaurant.owner.id = :ownerId AND o.status = 'DELIVERED'")
    long countDeliveredByOwner(@Param("ownerId") Long ownerId);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.status = 'DELIVERED'")
    BigDecimal sumPlatformDeliveredRevenue();

    @Query(value = "SELECT o FROM Order o JOIN FETCH o.restaurant JOIN FETCH o.customer ORDER BY o.createdAt DESC",
           countQuery = "SELECT COUNT(o) FROM Order o")
    Page<Order> findAllWithDetails(Pageable pageable);
}
