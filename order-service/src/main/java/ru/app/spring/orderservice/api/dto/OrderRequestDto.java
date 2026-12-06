package ru.app.spring.orderservice.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.HashSet;
import java.util.List;

public record OrderRequestDto(
        @NotNull Long customerId,
        @NotEmpty @Valid List<OrderItemDto> items
) {
    private static final int MAX_DISTINCT_PRODUCTS = 50;

    @AssertTrue(message = "Can't order more than 50 distinct products")
    boolean hasAllowedDistinctProducts() {
        if (items == null) return true;
        return items.stream()
                .map(OrderItemDto::productId)
                .distinct()
                .count() <= MAX_DISTINCT_PRODUCTS;
    }

    @AssertTrue(message = "Duplicate product in order: each product can appear only once")
    boolean hasNoDuplicateProducts() {
        if (items == null) return true;
        return items.stream()
                .map(OrderItemDto::productId)
                .allMatch(new HashSet<>()::add);
    }
}
