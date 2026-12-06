package ru.app.spring.orderservice.domain.external.kafka.outgoingDto;

import ru.app.spring.orderservice.domain.enums.OutboxEventType;

import java.time.Instant;
import java.util.UUID;

public record RefundRequestedCommandDto(
        UUID eventId,
        OutboxEventType type,
        Long orderId,
        Long paymentId,
        Instant occurredAt,
        int schemaVersion
) {}
