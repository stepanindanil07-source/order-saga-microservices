package ru.app.spring.orderservice.domain.exception.customException;

public class WarehouseReservationConflictException extends RuntimeException {
    public WarehouseReservationConflictException(String message) {
        super(message);
    }
}
