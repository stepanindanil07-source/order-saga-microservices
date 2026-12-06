package ru.app.spring.deliveryservice.domain.kafka.dto;

import ru.app.spring.deliveryservice.domain.enums.OutboxEventType;
import ru.app.spring.deliveryservice.domain.enums.ShipmentStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Outgoing to delivery-events, one shape for every shipment status change. */
public record ShipmentEventDto(
        UUID eventId,
        OutboxEventType eventType,
        Long orderId,
        Long shipmentId,
        ShipmentStatus status,
        LocalDate eta,
        Instant occurredAt,
        Integer schemaVersion
) {
}
