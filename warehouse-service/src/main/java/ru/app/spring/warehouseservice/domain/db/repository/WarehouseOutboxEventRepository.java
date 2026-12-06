package ru.app.spring.warehouseservice.domain.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.app.spring.warehouseservice.domain.db.entity.WarehouseOutboxEventEntity;
import ru.app.spring.warehouseservice.domain.enums.OutboxStatus;

import java.time.Instant;
import java.util.List;

public interface WarehouseOutboxEventRepository extends JpaRepository<WarehouseOutboxEventEntity, Long> {

    @Query("""
        SELECT o FROM WarehouseOutboxEventEntity o
        WHERE o.status = :status
        AND (o.lockedUntil IS NULL OR o.lockedUntil < :now)
        ORDER BY o.id
        LIMIT :limit
    """)
    List<WarehouseOutboxEventEntity> findForPublishing(
            @Param("status") OutboxStatus status,
            @Param("now") Instant now,
            @Param("limit") int limit
    );

    @Modifying
    @Query("""
        UPDATE WarehouseOutboxEventEntity o
        SET o.status = :newStatus,
            o.publishedAt = :publishedAt
        WHERE o.id = :id
        AND o.status = :currentStatus
    """)
    int markSent(
            @Param("id") Long id,
            @Param("currentStatus") OutboxStatus currentStatus,
            @Param("newStatus") OutboxStatus newStatus,
            @Param("publishedAt") Instant publishedAt
    );
}
