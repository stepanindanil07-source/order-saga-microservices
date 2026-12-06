package ru.app.spring.orderservice.domain.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.app.spring.orderservice.domain.db.entity.OrderOutboxEventEntity;
import ru.app.spring.orderservice.domain.enums.OutboxStatus;

import java.time.Instant;
import java.util.List;

public interface OrderOutboxEventRepository extends JpaRepository<OrderOutboxEventEntity, Long> {

    @Query(value = """
            SELECT *
            FROM orders_outbox_events
            WHERE status = 'NEW'
               OR (
                    status = 'PROCESSING'
                    AND locked_until <= CURRENT_TIMESTAMP
               )
            ORDER BY id
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    List<OrderOutboxEventEntity> findBatchForPublishing(
            @Param("batchSize") int batchSize
    );

    @Modifying
    @Query("""
        UPDATE OrderOutboxEventEntity e
        SET e.status = :newStatus,
            e.publishedAt = :publishedAt,
            e.lockedUntil = null
        WHERE e.id = :id
          AND e.status = :currentStatus
    """)
    int markSent(
            @Param("id") Long id,
            @Param("currentStatus") OutboxStatus currentStatus,
            @Param("newStatus") OutboxStatus newStatus,
            @Param("publishedAt") Instant publishedAt
    );
}
