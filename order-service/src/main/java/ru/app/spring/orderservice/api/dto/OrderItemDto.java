package ru.app.spring.orderservice.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderItemDto(
        @NotNull @Positive @Max(1000) Long productId,
        @NotNull @Positive @Max(1000) Integer quantity
) {
}
