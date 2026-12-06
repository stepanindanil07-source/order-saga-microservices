package ru.app.spring.orderservice.domain.enums;

public enum OutboxEventType {
    ORDER_CREATED,
    ORDER_CANCELED,
    PAYMENT_REQUESTED,
    REFUND_REQUESTED,
    ORDER_PAID
}
