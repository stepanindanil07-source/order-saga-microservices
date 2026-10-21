package ru.app.spring.orderservice.api.dto;

import ru.app.spring.orderservice.domain.enums.ProductStatus;

import java.math.BigDecimal;

public record AvoidWarehouseResponseDto(
    Long productId,
    ProductStatus productStatus,
    BigDecimal unitPrice
) {
}
