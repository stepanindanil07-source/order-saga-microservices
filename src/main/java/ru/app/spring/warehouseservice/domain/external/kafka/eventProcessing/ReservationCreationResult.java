package ru.app.spring.warehouseservice.domain.external.kafka.eventProcessing;

import ru.app.spring.warehouseservice.domain.exceptionWork.entity.InsufficientItem;

import java.util.List;

public record ReservationCreationResult(
        ReservationCreationOutcome outcome,
        Long reservationId,
        ReservationFailureReason failureReason,
        List<InsufficientItem> insufficientItems
) {
}