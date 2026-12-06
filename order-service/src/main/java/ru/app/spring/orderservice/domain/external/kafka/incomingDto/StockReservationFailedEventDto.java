package ru.app.spring.orderservice.domain.external.kafka.incomingDto;

import ru.app.spring.orderservice.domain.enums.InboxEventType;

import java.time.Instant;
import java.util.UUID;

public record StockReservationFailedEventDto(
        UUID eventId,
        InboxEventType eventType,
        Long orderId,
        Instant occurredAt,
        Integer schemaVersion
) {
}