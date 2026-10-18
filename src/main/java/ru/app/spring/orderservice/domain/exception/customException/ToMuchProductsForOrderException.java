package ru.app.spring.orderservice.domain.exception.customException;

public class ToMuchProductsForOrderException extends RuntimeException {
    public ToMuchProductsForOrderException(String message) {
        super(message);
    }
}
