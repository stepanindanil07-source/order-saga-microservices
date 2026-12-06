package ru.app.spring.orderservice.domain.exception.customException;

public class CanNotCancelOrderException extends RuntimeException {
    public CanNotCancelOrderException(String message) {
        super(message);
    }
}
