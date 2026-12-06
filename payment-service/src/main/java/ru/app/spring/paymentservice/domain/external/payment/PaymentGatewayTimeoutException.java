package ru.app.spring.paymentservice.domain.external.payment;

public class PaymentGatewayTimeoutException extends RuntimeException {
    public PaymentGatewayTimeoutException(String message) {
        super(message);
    }
    public PaymentGatewayTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
