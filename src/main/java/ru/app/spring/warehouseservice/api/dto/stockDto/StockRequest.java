package ru.app.spring.warehouseservice.api.dto.stockDto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StockRequest(
        @Positive @NotNull Integer quantity
) {
}
