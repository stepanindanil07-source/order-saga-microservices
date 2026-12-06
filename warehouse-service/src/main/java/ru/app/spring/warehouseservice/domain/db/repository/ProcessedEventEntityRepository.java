package ru.app.spring.warehouseservice.domain.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.app.spring.warehouseservice.domain.db.entity.ProcessedEventEntity;
import ru.app.spring.warehouseservice.domain.enums.InboxEventType;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProcessedEventEntityRepository extends JpaRepository<ProcessedEventEntity, Long> {

    @Modifying
    @Query(value = """
    INSERT INTO processed_events (
        event_id,
        event_type,
        order_id,
        processed_at
    )
    VALUES (
        :eventId,
        :eventType,
        :orderId,
        :processedAt
    )
    ON CONFLICT (event_id) DO NOTHING
    """, nativeQuery = true)
    int registerEvent(
            @Param("eventId") UUID eventId,
            @Param("eventType") InboxEventType eventType,
            @Param("orderId") Long orderId,
            @Param("processedAt") Instant processedAt
    );
}
