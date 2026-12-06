package ru.app.spring.warehouseservice.domain.exceptionWork.entity;

public record InsufficientItem(
        Long productId,
        Integer required,
        Integer available
) {
}
