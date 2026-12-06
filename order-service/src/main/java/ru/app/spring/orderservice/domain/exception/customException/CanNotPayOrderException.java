package ru.app.spring.orderservice.domain.exception.customException;

public class CanNotPayOrderException extends RuntimeException {
    public CanNotPayOrderException(String message) {
        super(message);
    }
}
