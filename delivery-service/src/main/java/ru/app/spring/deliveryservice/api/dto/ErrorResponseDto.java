package ru.app.spring.deliveryservice.api.dto;

import java.time.LocalDateTime;

public record ErrorResponseDto(
        int code,
        String message,
        String path,
        LocalDateTime time
) {
}
