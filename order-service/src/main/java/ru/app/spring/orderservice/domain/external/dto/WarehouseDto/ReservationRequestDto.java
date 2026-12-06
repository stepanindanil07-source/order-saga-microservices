package ru.app.spring.orderservice.domain.external.dto.WarehouseDto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.Map;

public record ReservationRequestDto(
        @Positive @NotNull Long orderId,
        @NotNull Map<Long, Integer> itemsForReservations
) {
}
