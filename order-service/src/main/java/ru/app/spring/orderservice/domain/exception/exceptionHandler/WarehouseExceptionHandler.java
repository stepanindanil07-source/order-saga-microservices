package ru.app.spring.orderservice.domain.exception.exceptionHandler;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import ru.app.spring.orderservice.domain.exception.customException.OrderedProductDeactivatedOnWarehouse;
import ru.app.spring.orderservice.domain.exception.customException.WarehouseReservationConflictException;
import ru.app.spring.orderservice.domain.exception.dto.ExceptionDto;

import java.time.LocalDateTime;

@ControllerAdvice
@Slf4j
@RequiredArgsConstructor
public class WarehouseExceptionHandler {

    private final HttpServletRequest request;

    @ExceptionHandler(CallNotPermittedException.class)
    public ResponseEntity<ExceptionDto> handleCircuitBreakerOpen(
            CallNotPermittedException e,
            HttpServletRequest request
    ) {
        log.warn("Warehouse circuit breaker is open, path={}", request.getRequestURI());

        var exceptionDto = new ExceptionDto(
                HttpStatus.SERVICE_UNAVAILABLE.value(),
                "WarehouseService is temporarily unavailable. Please retry later.",
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(exceptionDto);
    }

    @ExceptionHandler(WarehouseReservationConflictException.class)
    public ResponseEntity<ExceptionDto> handleWarehouseReservationConflict(
            WarehouseReservationConflictException e
    ) {
        log.warn("Warehouse reservation conflict: {}", e.getMessage());

        var exceptionDto = new ExceptionDto(
                HttpStatus.CONFLICT.value(),
                "Warehouse could not reserve requested products",
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exceptionDto);
    }

    @ExceptionHandler(exception = {
        HttpClientErrorException.Conflict.class,
        OrderedProductDeactivatedOnWarehouse.class
    })
    public ResponseEntity<ExceptionDto> handleWarehouseConflict(
            HttpClientErrorException.Conflict e,
            HttpServletRequest request
    ) {
        log.warn(
                "WarehouseService rejected reservation: {}",
                e.getResponseBodyAsString()
        );

        var exceptionDto = new ExceptionDto(
                HttpStatus.CONFLICT.value(),
                "Warehouse could not reserve requested products",
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exceptionDto);
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<ExceptionDto> handleWarehouseUnavailable(
            ResourceAccessException e,
            HttpServletRequest request
    ) {
        log.error("Cannot connect to WarehouseService", e);

        var exceptionDto = new ExceptionDto(
                HttpStatus.SERVICE_UNAVAILABLE.value(),
                "WarehouseService is temporarily unavailable",
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(exceptionDto);
    }

    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<ExceptionDto> handleWarehouseHttpError(
            RestClientResponseException e,
            HttpServletRequest request
    ) {
        log.error(
                "WarehouseService returned HTTP {}: {}",
                e.getStatusCode().value(),
                e.getResponseBodyAsString()
        );

        HttpStatusCode responseStatus = e.getStatusCode().is4xxClientError()
                ? e.getStatusCode()
                : HttpStatus.BAD_GATEWAY;

        String message = e.getStatusCode().is4xxClientError()
                ? "WarehouseService rejected the request"
                : "WarehouseService returned an error";

        var exceptionDto = new ExceptionDto(
                responseStatus.value(),
                message,
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity
                .status(responseStatus)
                .body(exceptionDto);
    }

}
