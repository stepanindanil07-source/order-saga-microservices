package ru.app.spring.warehouseservice.domain.external.kafka.eventProcessing;

public record InsufficientItemDto(
        Long productId,
        Integer requested,
        Integer available
) {
}