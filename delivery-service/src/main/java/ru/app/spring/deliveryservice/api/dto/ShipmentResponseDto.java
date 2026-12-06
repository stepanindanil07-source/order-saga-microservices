package ru.app.spring.deliveryservice.api.dto;

import ru.app.spring.deliveryservice.domain.enums.ShipmentStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record ShipmentResponseDto(
        Long id,
        Long orderId,
        Long customerId,
        ShipmentStatus status,
        LocalDate eta,
        Instant createdAt,
        Instant dispatchedAt,
        Instant deliveredAt,
        List<StatusChangeDto> history
) {
    public record StatusChangeDto(ShipmentStatus from, ShipmentStatus to, Instant at) {
    }
}
