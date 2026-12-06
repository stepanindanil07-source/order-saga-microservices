package ru.app.spring.deliveryservice.domain.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.app.spring.deliveryservice.domain.db.entity.ProcessedEventEntity;

import java.time.Instant;
import java.util.UUID;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEventEntity, UUID> {

    /** Inbox: returns 0 if this eventId was already handled. */
    @Modifying
    @Query(value = """
        INSERT INTO processed_events (event_id, event_type, order_id, processed_at)
        VALUES (:eventId, :eventType, :orderId, :processedAt)
        ON CONFLICT (event_id) DO NOTHING
    """, nativeQuery = true)
    int registerEvent(
            @Param("eventId") UUID eventId,
            @Param("eventType") String eventType,
            @Param("orderId") Long orderId,
            @Param("processedAt") Instant processedAt
    );
}
