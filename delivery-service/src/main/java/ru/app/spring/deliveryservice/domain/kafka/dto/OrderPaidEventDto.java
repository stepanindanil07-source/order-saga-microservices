package ru.app.spring.deliveryservice.domain.kafka.dto;

import java.time.Instant;
import java.util.UUID;

/** Incoming from order-events. Items are sent too, but delivery does not need them. */
public record OrderPaidEventDto(
        UUID eventId,
        String eventType,
        Long orderId,
        Long customerId,
        Instant occurredAt,
        Integer schemaVersion
) {
}
