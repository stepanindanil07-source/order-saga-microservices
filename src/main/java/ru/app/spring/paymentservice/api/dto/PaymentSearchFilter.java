package ru.app.spring.paymentservice.api.dto;

import ru.app.spring.paymentservice.domain.enums.CurrencyType;

import java.math.BigDecimal;

public record PaymentSearchFilter(
        Long orderId,
        BigDecimal amount,
        CurrencyType currencyType,
        Integer pageSize,
        Integer pageNumber
) {
}
