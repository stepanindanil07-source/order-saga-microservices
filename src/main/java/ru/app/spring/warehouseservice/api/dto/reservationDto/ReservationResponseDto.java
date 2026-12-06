package ru.app.spring.warehouseservice.api.dto.reservationDto;

import ru.app.spring.warehouseservice.domain.enums.ReservationStatus;

import java.util.List;


public record ReservationResponseDto(
        Long id,
        Long orderId,
        List<ReservationItemDto> ReservationItems,
        ReservationStatus reservationStatus
) {
}
