package ru.app.spring.orderservice.domain.external.dto;

import ru.app.spring.orderservice.domain.external.enums.ReservationStatus;

import java.util.Map;

public record ReservationResponseDto(
        Long id,
        Long orderId,
        Map<Long,Integer> reservedItems,
        ReservationStatus reservationStatus
) {
}
