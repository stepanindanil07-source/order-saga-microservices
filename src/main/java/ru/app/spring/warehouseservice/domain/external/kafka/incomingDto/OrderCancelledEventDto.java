package ru.app.spring.warehouseservice.domain.external.kafka.incomingDto;

import ru.app.spring.warehouseservice.domain.enums.InboxEventType;

import java.time.Instant;
import java.util.UUID;

public record OrderCancelledEventDto(
        UUID eventId,
        InboxEventType eventType,
        Long orderId,
        Instant occurredAt,
        Integer schemaVersion
) {
}