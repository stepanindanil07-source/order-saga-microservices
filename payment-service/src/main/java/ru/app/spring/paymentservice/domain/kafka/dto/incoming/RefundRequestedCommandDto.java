package ru.app.spring.paymentservice.domain.kafka.dto.incoming;

import ru.app.spring.paymentservice.domain.enums.InboxEventType;

import java.time.Instant;
import java.util.UUID;

public record RefundRequestedCommandDto(
        UUID eventId,
        InboxEventType type,
        Long orderId,
        Long paymentId,
        Instant occurredAt,
        int schemaVersion
) {}
