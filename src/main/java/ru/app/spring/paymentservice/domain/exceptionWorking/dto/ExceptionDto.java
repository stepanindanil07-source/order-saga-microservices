package ru.app.spring.paymentservice.domain.exceptionWorking.dto;

import java.time.LocalDateTime;

public record ExceptionDto(
        int code,
        String message,
        String path,
        LocalDateTime time
) {
}
