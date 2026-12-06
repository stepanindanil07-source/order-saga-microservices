package ru.app.spring.warehouseservice.domain.external.kafka.eventProcessing;

import ru.app.spring.warehouseservice.domain.enums.OutboxEventType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StockReservationFailedEventDto(
        UUID eventId,
        OutboxEventType eventType,
        Long orderId,
        String failureReason,
        List<InsufficientItemDto> insufficientItems,
        Instant occurredAt,
        Integer schemaVersion
) {
}
