package ru.app.spring.orderservice.domain.enums;

public enum InboxEventType {
    STOCK_RESERVED,
    STOCK_RESERVATION_FAILED,
    PAYMENT_SUCCEEDED,
    PAYMENT_FAILED,
    PAYMENT_REFUNDED,
    REFUND_FAILED
}
