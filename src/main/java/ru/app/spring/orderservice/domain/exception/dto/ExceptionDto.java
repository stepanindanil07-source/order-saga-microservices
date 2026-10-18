package ru.app.spring.orderservice.domain.exception.dto;

import java.time.LocalDateTime;

public record ExceptionDto(
        String excceptionName,
        LocalDateTime time
) {
}
