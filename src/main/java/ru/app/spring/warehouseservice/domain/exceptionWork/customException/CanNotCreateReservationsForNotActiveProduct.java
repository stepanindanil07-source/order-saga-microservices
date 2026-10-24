package ru.app.spring.warehouseservice.domain.exceptionWork.customException;

public class CanNotCreateReservationsForNotActiveProduct extends RuntimeException {
    public CanNotCreateReservationsForNotActiveProduct(String message) {
        super(message);
    }
}
