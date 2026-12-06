package ru.app.spring.paymentservice.api.dto;

import jakarta.validation.constraints.*;
import ru.app.spring.paymentservice.domain.enums.CurrencyType;

import java.math.BigDecimal;

public record PaymentRequestDto(
        @Positive @NotNull Long orderId,
        @Digits(integer = 11, fraction = 2) @DecimalMin("0,01") BigDecimal amount,
        @NotBlank CurrencyType currencyType
) {
}
