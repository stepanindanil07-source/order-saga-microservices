package ru.app.spring.orderservice.domain.enums;

public enum PaymentEventProcessingResult {
    APPLIED,
    DUPLICATE,
    IGNORED,
    LATE_PAYMENT_REFUND_REQUESTED
}
