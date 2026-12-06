package ru.app.spring.orderservice.domain.external.kafka.incomingDto;

import ru.app.spring.orderservice.domain.enums.InboxEventType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Incoming from delivery-events: one shape for every shipment status change. */
public record ShipmentEventDto(
        UUID eventId,
        InboxEventType eventType,
        Long orderId,
        Long shipmentId,
        String status,
        LocalDate eta,
        Instant occurredAt,
        Integer schemaVersion
) {
}
