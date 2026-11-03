package ru.app.spring.orderservice.domain.exception.customException;

public class PaymentWasFailedException extends RuntimeException {
    public PaymentWasFailedException(String message) {
        super(message);
    }
}
