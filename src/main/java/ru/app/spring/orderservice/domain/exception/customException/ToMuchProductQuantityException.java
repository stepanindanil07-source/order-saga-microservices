package ru.app.spring.orderservice.domain.exception.customException;

public class ToMuchProductQuantityException extends RuntimeException {
    public ToMuchProductQuantityException(String message) {
        super(message);
    }
}
