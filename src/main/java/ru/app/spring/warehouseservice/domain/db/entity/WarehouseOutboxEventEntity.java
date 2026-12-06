package ru.app.spring.warehouseservice.domain.db.entity;

import jakarta.persistence.*;
import lombok.*;
import ru.app.spring.warehouseservice.domain.enums.OutboxEventType;
import ru.app.spring.warehouseservice.domain.enums.OutboxStatus;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "warehouse_outbox_events")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class WarehouseOutboxEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type")
    private OutboxEventType eventType;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "payload", columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private OutboxStatus status;

    @Column(name = "attempt_count")
    private Integer attemptCount;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "published_at")
    private Instant publishedAt;
}
