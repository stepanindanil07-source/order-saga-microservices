package ru.app.spring.orderservice.domain.external.dto.PaymentServiceDro;

public enum PaymentStatus {
    PENDING,
    SUCCEEDED,
    FAILED,
    REFUNDING,
    REFUNDED
}
