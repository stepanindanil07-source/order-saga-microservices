package ru.app.spring.paymentservice.api.dto;

import ru.app.spring.paymentservice.domain.enums.PaymentStatus;
import ru.app.spring.paymentservice.domain.enums.CurrencyType;

import java.math.BigDecimal;

public record PaymentResponseDto(
        Long id,
        Long orderId,
        BigDecimal amount,
        CurrencyType currencyType,
        PaymentStatus status
) {
}
