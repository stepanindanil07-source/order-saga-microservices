package ru.app.spring.orderservice.domain.enums;

public enum OrderStatus {
    CREATED,
    RESERVING,
    RESERVED,
    REJECTED,
    CANCELLED,
    PAYMENT_PENDING,
    PAID,
    CANCELLING,
    REFUND_FAILED,
    SHIPPED,
    DELIVERED
}
