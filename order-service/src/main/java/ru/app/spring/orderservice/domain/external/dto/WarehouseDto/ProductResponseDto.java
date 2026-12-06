package ru.app.spring.orderservice.domain.external.dto.WarehouseDto;

import com.fasterxml.jackson.annotation.JsonAlias;

import ru.app.spring.orderservice.domain.external.enums.ProductStatus;

import java.math.BigDecimal;

public record ProductResponseDto (
        @JsonAlias("id") Long productId,
        String name,
        String  sku,
        BigDecimal price,
        ProductStatus status
) {
}
