package ru.app.spring.orderservice.domain.external.dto;

import ru.app.spring.orderservice.domain.external.enums.ProductStatus;

import java.math.BigDecimal;

public record GetItemsFromWarehouseToCheckStatusResponseDto(
    Long productId,
    ProductStatus productStatus,
    BigDecimal unitPrice
) {
}
