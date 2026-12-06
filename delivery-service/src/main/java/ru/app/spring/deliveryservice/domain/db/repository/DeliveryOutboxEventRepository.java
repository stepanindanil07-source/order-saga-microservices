package ru.app.spring.deliveryservice.domain.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.app.spring.deliveryservice.domain.db.entity.DeliveryOutboxEventEntity;
import ru.app.spring.deliveryservice.domain.enums.OutboxStatus;

import java.time.Instant;
import java.util.List;

public interface DeliveryOutboxEventRepository extends JpaRepository<DeliveryOutboxEventEntity, Long> {

    @Query("""
        SELECT o FROM DeliveryOutboxEventEntity o
        WHERE o.status = :status
        ORDER BY o.id
        LIMIT :limit
    """)
    List<DeliveryOutboxEventEntity> findForPublishing(
            @Param("status") OutboxStatus status,
            @Param("limit") int limit
    );

    @Modifying
    @Query("""
        UPDATE DeliveryOutboxEventEntity o
        SET o.status = :newStatus,
            o.publishedAt = :publishedAt,
            o.attemptCount = o.attemptCount + 1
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
