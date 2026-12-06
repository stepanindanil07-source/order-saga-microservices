package ru.app.spring.paymentservice.domain.exceptionWorking.customException;

public class CannotCreatePaymentException extends RuntimeException {
    public CannotCreatePaymentException(String message) {
        super(message);
    }
}
