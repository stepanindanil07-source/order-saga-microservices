package ru.app.spring.orderservice.domain.external.dto;

import ru.app.spring.orderservice.domain.external.enums.ReservationStatus;

import java.util.Map;

public record СreateReservationForOrderItemsResponseDto(
        Long id,
        Map<Long,Integer> reservedItems,
        ReservationStatus reservationStatus
) {
}
