package ru.app.spring.warehouseservice.api.dto.reservationDto;

public record InsufficientItem(
        Long productId,
        Integer required,
        Integer available
) {
}
