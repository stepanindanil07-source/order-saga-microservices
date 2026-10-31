package ru.app.spring.paymentservice.domain.exceptionWorking.customException;

public class CannotRefundPaymentException extends RuntimeException {
    public CannotRefundPaymentException(String message) {
        super(message);
    }
}
