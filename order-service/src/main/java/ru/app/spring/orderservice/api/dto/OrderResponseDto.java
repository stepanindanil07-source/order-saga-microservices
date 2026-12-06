package ru.app.spring.orderservice.api.dto;

import ru.app.spring.orderservice.domain.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record OrderResponseDto(
        Long id,
        Long customerId,
        List<OrderItemDto> items,
        BigDecimal totalAmount,
        OrderStatus status,
        LocalDateTime createdAt
) {
}
