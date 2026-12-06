package ru.app.spring.orderservice.domain.exception.customException;

public class ToManyProductsForOrderException extends RuntimeException {
    public ToManyProductsForOrderException(String message) {
        super(message);
    }
}
