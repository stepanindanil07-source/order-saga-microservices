package ru.app.spring.orderservice.domain.external.dto.PaymentServiceDro;

import java.math.BigDecimal;

public record PaymentResponseDto(
        Long id,
        Long orderId,
        BigDecimal amount,
        CurrencyType currencyType,
        PaymentStatus status
) {
}