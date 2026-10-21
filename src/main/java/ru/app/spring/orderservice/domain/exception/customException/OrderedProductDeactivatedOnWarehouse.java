package ru.app.spring.orderservice.domain.exception.customException;

public class OrderedProductDeactivatedOnWarehouse extends RuntimeException {
    public OrderedProductDeactivatedOnWarehouse(String message) {
        super(message);
    }
}
