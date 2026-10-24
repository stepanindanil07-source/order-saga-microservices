package ru.app.spring.warehouseservice.api.dto.reservationDto;

import ru.app.spring.warehouseservice.domain.enums.ReservationStatus;

import java.util.Map;

public record ReservationResponseDto(
        Long id,
        Long orderId,
        Map<Long,Integer> reservedItems,
        ReservationStatus reservationStatus
) {
}
