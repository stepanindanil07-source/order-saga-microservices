package ru.app.spring.warehouseservice.domain.exceptionWork.dto;

import java.time.LocalDateTime;

public record ErrorResponseDto(
        int code,
        String message,
        String path,
        LocalDateTime time
){
}
