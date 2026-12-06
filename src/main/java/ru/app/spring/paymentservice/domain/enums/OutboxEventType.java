package ru.app.spring.paymentservice.domain.enums;

public enum OutboxEventType {
    PAYMENT_SUCCEEDED,
    PAYMENT_FAILED,
    PAYMENT_REFUNDED,
    REFUND_FAILED
}
