package ru.app.spring.orderservice.domain.exception.customException;

public class SettingPaymentIdForOrderException extends RuntimeException {
    public SettingPaymentIdForOrderException(String message) {
        super(message);
    }
}
