package ru.app.spring.orderservice.domain.exception.dto;

import java.time.LocalDateTime;

public record ExceptionDto(
        int code,
        String message,
        String path,
        LocalDateTime time
) {
}
