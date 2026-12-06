package ru.app.spring.orderservice.domain.external.kafka.outgoingDto;

import ru.app.spring.orderservice.domain.enums.CurrencyType;
import ru.app.spring.orderservice.domain.enums.OutboxEventType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentRequestedCommandDto(
        UUID eventId,
        OutboxEventType type,
        Long orderId,
        BigDecimal amount,
        CurrencyType currency,
        String idempotencyKey,
        Instant occurredAt,
        int schemaVersion
) {}
