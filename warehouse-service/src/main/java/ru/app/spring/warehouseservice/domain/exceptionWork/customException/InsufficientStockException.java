package ru.app.spring.warehouseservice.domain.exceptionWork.customException;

import ru.app.spring.warehouseservice.domain.exceptionWork.entity.InsufficientItem;

import java.util.List;

public class InsufficientStockException extends RuntimeException {
    private final List<InsufficientItem> insufficientItems;

    public InsufficientStockException(
            String message, List<InsufficientItem> insufficientItems
    ) {
        super(message);
        this.insufficientItems = List.copyOf(insufficientItems);
    }

    public List<InsufficientItem> getInsufficientItems() {
        return insufficientItems;
    }
}
