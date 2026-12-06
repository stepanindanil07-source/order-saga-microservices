package ru.app.spring.orderservice.domain.external.kafka.outgoingDto;

import ru.app.spring.orderservice.api.dto.OrderItemDto;
import ru.app.spring.orderservice.domain.enums.OutboxEventType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderCreatedEventDto (
        UUID eventId,
        OutboxEventType eventType,
        Long orderId,
        List<OrderItemDto> items,
        Instant occurredAt,
        Integer schemaVersion
){

}
