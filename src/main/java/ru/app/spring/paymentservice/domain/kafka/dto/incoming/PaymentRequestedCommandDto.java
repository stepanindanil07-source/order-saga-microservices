package ru.app.spring.paymentservice.domain.kafka.dto.incoming;

import ru.app.spring.paymentservice.domain.enums.CurrencyType;
import ru.app.spring.paymentservice.domain.enums.InboxEventType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentRequestedCommandDto(
        UUID eventId,
        InboxEventType type,
        Long orderId,
        BigDecimal amount,
        CurrencyType currency,
        String idempotencyKey,
        Instant occurredAt,
        int schemaVersion
) {}
