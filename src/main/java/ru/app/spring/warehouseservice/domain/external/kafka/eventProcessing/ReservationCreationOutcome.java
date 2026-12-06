package ru.app.spring.warehouseservice.domain.external.kafka.eventProcessing;

public enum ReservationCreationOutcome {
    CREATED,
    REJECTED,
    ALREADY_EXISTS
}