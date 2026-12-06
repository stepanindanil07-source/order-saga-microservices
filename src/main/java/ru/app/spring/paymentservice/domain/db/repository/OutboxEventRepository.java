package ru.app.spring.paymentservice.domain.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.app.spring.paymentservice.domain.db.entity.OutboxEventEntity;
import ru.app.spring.paymentservice.domain.enums.OutboxStatus;

import java.time.Instant;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEventEntity, Long> {

    @Query("""
        SELECT o FROM OutboxEventEntity o
        WHERE o.status = :status
        AND (o.lockedUntil IS NULL OR o.lockedUntil < :now)
        ORDER BY o.id
        LIMIT :limit
    """)
    List<OutboxEventEntity> findForPublishing(
            @Param("status") OutboxStatus status,
            @Param("now") Instant now,
            @Param("limit") int limit
    );

    @Modifying
    @Query("""
        UPDATE OutboxEventEntity o
        SET o.status = :newStatus,
            o.lockedUntil = :lockedUntil,
            o.attemptCount = o.attemptCount + 1
        WHERE o.id = :id
        AND o.status = :currentStatus
    """)
    int markProcessing(
            @Param("id") Long id,
            @Param("currentStatus") OutboxStatus currentStatus,
            @Param("newStatus") OutboxStatus newStatus,
            @Param("lockedUntil") Instant lockedUntil
    );

    @Modifying
    @Query("""
        UPDATE OutboxEventEntity o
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
