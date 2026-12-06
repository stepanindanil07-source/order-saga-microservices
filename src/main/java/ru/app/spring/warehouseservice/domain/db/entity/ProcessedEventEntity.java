package ru.app.spring.warehouseservice.domain.db.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.app.spring.warehouseservice.domain.enums.InboxEventType;

import java.time.Instant;
import java.util.UUID;


@Entity
@Table(name = "processed_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProcessedEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "event_id")
    private UUID eventId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type")
    private InboxEventType eventType;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "processed_at")
    private Instant processedAt;
}
