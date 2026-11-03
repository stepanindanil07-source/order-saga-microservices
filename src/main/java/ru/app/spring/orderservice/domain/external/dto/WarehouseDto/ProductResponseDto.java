package ru.app.spring.orderservice.domain.external.dto.WarehouseDto;

import ru.app.spring.orderservice.domain.external.enums.ProductStatus;

import java.math.BigDecimal;

public record ProductResponseDto (
        Long productId,
        String name,
        String  sku,
        BigDecimal price,
        ProductStatus status
) {
}
