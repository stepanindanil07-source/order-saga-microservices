package ru.app.spring.warehouseservice.domain.external.kafka.incomingDto;

import ru.app.spring.warehouseservice.domain.enums.InboxEventType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderPaidEventDto(
        UUID eventId,
        InboxEventType eventType,
        Long orderId,
        Long customerId,
        List<OrderItemDto> items,
        Instant occurredAt,
        Integer schemaVersion
) {
}
