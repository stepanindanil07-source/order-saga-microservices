package ru.app.spring.warehouseservice.domain.exceptionWork.dto;

import ru.app.spring.warehouseservice.api.dto.reservationDto.InsufficientItem;

import java.time.LocalDateTime;
import java.util.List;

public record InsufficientStockExceptionResponseDto(
        int code,
        String message,
        String path,
        LocalDateTime time,
        List<InsufficientItem> insufficientItems
) {
}
