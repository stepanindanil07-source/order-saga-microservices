package ru.app.spring.warehouseservice.domain.external.kafka.eventProcessing;

public enum ReservationFailureReason {
    PRODUCT_NOT_FOUND,
    PRODUCT_NOT_ACTIVE,
    INSUFFICIENT_STOCK
}