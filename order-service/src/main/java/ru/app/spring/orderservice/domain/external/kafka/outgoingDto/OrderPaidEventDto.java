package ru.app.spring.orderservice.domain.external.kafka.outgoingDto;

import ru.app.spring.orderservice.api.dto.OrderItemDto;
import ru.app.spring.orderservice.domain.enums.OutboxEventType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Published to order-events when an order becomes PAID.
 * Warehouse commits the reservation, Delivery creates a shipment.
 */
public record OrderPaidEventDto(
        UUID eventId,
        OutboxEventType eventType,
        Long orderId,
        Long customerId,
        List<OrderItemDto> items,
        Instant occurredAt,
        Integer schemaVersion
) {
}
