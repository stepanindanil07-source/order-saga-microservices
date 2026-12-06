package ru.app.spring.orderservice.domain.external.kafka.outgoingDto;

import ru.app.spring.orderservice.domain.enums.OutboxEventType;

import java.time.Instant;
import java.util.UUID;

public record OrderCancelledEventDto(
        UUID eventId,
        OutboxEventType eventType,
        Long orderId,
        Instant occurredAt,
        Integer schemaVersion
) {
}
