package ru.app.spring.orderservice.domain.exception.customException;

public class ToManyProductQuantityException extends RuntimeException {
    public ToManyProductQuantityException(String message) {
        super(message);
    }
}
