package ru.app.spring.orderservice.api.dto;

import ru.app.spring.orderservice.domain.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public record OrderResponseDto(
        Long id,
        Long customerId,
        Map<Long, Integer> orderItemsMap,
        BigDecimal totalAmount,
        OrderStatus status,
        LocalDateTime createdAt
) {
}
