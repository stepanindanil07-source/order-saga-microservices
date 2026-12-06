package ru.app.spring.deliveryservice.domain.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.app.spring.deliveryservice.domain.db.entity.ShipmentEntity;
import ru.app.spring.deliveryservice.domain.enums.ShipmentStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ShipmentRepository extends JpaRepository<ShipmentEntity, Long> {

    Optional<ShipmentEntity> findByOrderId(Long orderId);

    /**
     * Conditional status change: returns 0 when the shipment is no longer in {@code currentStatus},
     * so two concurrent transitions can never both succeed.
     */
    @Modifying(clearAutomatically = true)
    @Query("""
        UPDATE ShipmentEntity s
        SET s.status = :newStatus,
            s.updatedAt = :now,
            s.dispatchedAt = CASE WHEN :newStatus = ru.app.spring.deliveryservice.domain.enums.ShipmentStatus.DISPATCHED
                                  THEN :now ELSE s.dispatchedAt END,
            s.deliveredAt = CASE WHEN :newStatus = ru.app.spring.deliveryservice.domain.enums.ShipmentStatus.DELIVERED
                                 THEN :now ELSE s.deliveredAt END
        WHERE s.id = :id
        AND s.status = :currentStatus
    """)
    int changeStatusIfCurrent(
            @Param("id") Long id,
            @Param("currentStatus") ShipmentStatus currentStatus,
            @Param("newStatus") ShipmentStatus newStatus,
            @Param("now") Instant now
    );

    @Query("""
        SELECT s.id FROM ShipmentEntity s
        WHERE s.status = :status
        AND s.updatedAt < :before
        ORDER BY s.updatedAt
        LIMIT :limit
    """)
    List<Long> findIdsInStatusSince(
            @Param("status") ShipmentStatus status,
            @Param("before") Instant before,
            @Param("limit") int limit
    );
}
