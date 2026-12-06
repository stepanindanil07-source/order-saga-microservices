package ru.app.spring.warehouseservice.api.dto.reservationDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;
import java.util.Map;

public record ReservationRequestDto(
        @Positive @NotNull Long orderId,
        @NotEmpty @Valid List<ReservationItemDto> ReservationItems
) {
}
