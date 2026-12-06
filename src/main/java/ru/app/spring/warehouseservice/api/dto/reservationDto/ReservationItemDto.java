package ru.app.spring.warehouseservice.api.dto.reservationDto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReservationItemDto (
    @NotNull @Positive Long productId,
    @NotNull @Positive Integer quantity
){
}
