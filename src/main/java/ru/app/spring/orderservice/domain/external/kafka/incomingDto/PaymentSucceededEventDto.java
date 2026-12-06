package ru.app.spring.orderservice.domain.external.kafka.incomingDto;

import ru.app.spring.orderservice.domain.enums.InboxEventType;

import java.time.Instant;
import java.util.UUID;

public record PaymentSucceededEventDto(
        UUID eventId,
        InboxEventType type,
        Long orderId,
        Long paymentId,
        Instant occurredAt,
        int schemaVersion
) {}
