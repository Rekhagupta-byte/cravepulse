package com.cravepulse.restaurant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {

    @Query("""
            SELECT r FROM Restaurant r
            WHERE r.approvalStatus = 'APPROVED'
              AND (:search IS NULL OR LOWER(r.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(r.cuisine) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:city IS NULL OR LOWER(r.city) = LOWER(:city))
              AND (:cuisine IS NULL OR LOWER(r.cuisine) = LOWER(:cuisine))
            ORDER BY r.open DESC, r.averageRating DESC, r.id ASC
            """)
    Page<Restaurant> searchApproved(
            @Param("search") String search,
            @Param("city") String city,
            @Param("cuisine") String cuisine,
            Pageable pageable);

    List<Restaurant> findByOwnerIdOrderByIdAsc(Long ownerId);

    Optional<Restaurant> findByIdAndOwnerId(Long id, Long ownerId);

    Page<Restaurant> findByApprovalStatus(ApprovalStatus status, Pageable pageable);

    long countByApprovalStatus(ApprovalStatus status);
}
