package ru.app.spring.paymentservice.domain.exceptionWorking.customException;

public class SameIdempotencyKeyButAnotherBodyException extends RuntimeException {
    public SameIdempotencyKeyButAnotherBodyException(String message) {
        super(message);
    }
}
