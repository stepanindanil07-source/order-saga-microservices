package ru.app.spring.orderservice.domain.exception.customException;

public class CanNotRefundOrderException extends RuntimeException {
    public CanNotRefundOrderException(String message) {
        super(message);
    }
}