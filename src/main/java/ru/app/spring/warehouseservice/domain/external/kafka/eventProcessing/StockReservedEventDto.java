package ru.app.spring.warehouseservice.domain.external.kafka.eventProcessing;

import ru.app.spring.warehouseservice.domain.enums.OutboxEventType;

import java.time.Instant;
import java.util.UUID;

public record StockReservedEventDto(
        UUID eventId,
        OutboxEventType eventType,
        Long orderId,
        Instant occurredAt,
        Integer schemaVersion
) {
}
