package ru.app.spring.orderservice.domain.external.dto.PaymentServiceDro;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record PaymentRequestDto(
        Long orderId,
        BigDecimal amount,
        CurrencyType currencyType
) {
}
