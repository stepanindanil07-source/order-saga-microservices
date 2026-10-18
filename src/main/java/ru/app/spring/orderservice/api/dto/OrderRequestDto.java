package ru.app.spring.orderservice.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.HashMap;
import java.util.Map;

public record OrderRequestDto(
        @NotNull
        Long customerId,
        @NotNull
        HashMap<@NotNull @Positive Long, @NotNull @Positive Integer> orderItemsMap
) {
}
