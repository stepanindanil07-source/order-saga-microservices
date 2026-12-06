package ru.app.spring.warehouseservice.domain.external.kafka.incomingDto;

public record OrderItemDto(
        Long productId,
        Integer quantity
) {
}
