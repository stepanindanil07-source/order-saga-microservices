package ru.app.spring.warehouseservice.domain.exceptionWork.customException;

public class ValueAlreadySetException extends RuntimeException {
    public ValueAlreadySetException(String message) {
        super(message);
    }
}
