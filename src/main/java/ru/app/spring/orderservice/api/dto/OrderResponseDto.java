package ru.app.spring.orderservice.api.dto;

import ru.app.spring.orderservice.domain.enums.OrderStatus;

import java.math.BigDecimal;
import java.util.HashMap;

public record OrderResponseDto(
        Long customerId,
        HashMap<Long, Integer> orderItemsMap,
        BigDecimal totalAmount,
        OrderStatus status
) {
}
