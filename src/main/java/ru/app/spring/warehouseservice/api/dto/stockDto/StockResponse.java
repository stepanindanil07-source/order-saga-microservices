package ru.app.spring.warehouseservice.api.dto.stockDto;

import ru.app.spring.warehouseservice.api.dto.productDto.ProductResponseDto;

public record StockResponse(
        ProductResponseDto productDto,
        Integer quantity,
        Integer reserved,
        Integer available
) {
}
