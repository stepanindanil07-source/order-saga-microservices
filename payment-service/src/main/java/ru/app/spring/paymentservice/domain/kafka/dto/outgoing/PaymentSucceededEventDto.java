package ru.app.spring.paymentservice.domain.kafka.dto.outgoing;

import ru.app.spring.paymentservice.domain.enums.OutboxEventType;

import java.time.Instant;
import java.util.UUID;

public record PaymentSucceededEventDto(
        UUID eventId,
        OutboxEventType type,
        Long orderId,
        Long paymentId,
        Instant occurredAt,
        int schemaVersion
) {}
