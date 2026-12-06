package ru.app.spring.deliveryservice.domain.kafka.dto;

import java.time.Instant;
import java.util.UUID;

public record OrderCancelledEventDto(
        UUID eventId,
        String eventType,
        Long orderId,
        Instant occurredAt,
        Integer schemaVersion
) {
}
