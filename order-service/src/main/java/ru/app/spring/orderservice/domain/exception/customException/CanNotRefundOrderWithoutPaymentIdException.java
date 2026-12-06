package ru.app.spring.orderservice.domain.exception.customException;

public class CanNotRefundOrderWithoutPaymentIdException extends RuntimeException {
    public CanNotRefundOrderWithoutPaymentIdException(String message) {
        super(message);
    }
}
