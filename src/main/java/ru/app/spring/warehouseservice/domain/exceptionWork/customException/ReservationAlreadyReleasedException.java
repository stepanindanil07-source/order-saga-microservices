package ru.app.spring.warehouseservice.domain.exceptionWork.customException;

public class ReservationAlreadyReleasedException extends RuntimeException {
    public ReservationAlreadyReleasedException(String message) {
        super(message);
    }
}
