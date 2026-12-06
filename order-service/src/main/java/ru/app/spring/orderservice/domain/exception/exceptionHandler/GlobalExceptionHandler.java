package ru.app.spring.orderservice.domain.exception.exceptionHandler;

import tools.jackson.core.exc.StreamReadException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import ru.app.spring.orderservice.domain.exception.customException.*;
import ru.app.spring.orderservice.domain.exception.dto.ExceptionDto;

import java.time.LocalDateTime;

@ControllerAdvice
@Slf4j
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final HttpServletRequest request;

    @ExceptionHandler(exception = {
            PaymentWasFailedException.class,
    })
    public ResponseEntity<ExceptionDto> handlePaymentException(Exception e){
        log.error("Handle Payment Exception: {}", e.getMessage());

        var exceptionDto = new ExceptionDto(
                HttpStatus.PAYMENT_REQUIRED.value(),
                "Payment Exception",
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED)
                .body(exceptionDto);
    }

    @ExceptionHandler(exception = {
            CanNotCancelOrderException.class,
            CanNotPayOrderException.class,
            CanNotRefundOrderException.class,
            OrderedProductDeactivatedOnWarehouse.class
    })
    public ResponseEntity<ExceptionDto> handleConflictException(
            Exception e
    ){
        log.error("Handle Conflict Exception: {}", e.getMessage());

        var exceptionDto = new ExceptionDto(
                HttpStatus.CONFLICT.value(),
                e.getMessage(),
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(exceptionDto);
    }

    @ExceptionHandler(exception = {
            EntityNotFoundException.class
    })
    public ResponseEntity<ExceptionDto> handleNotFoundException(
            Exception e
    ){
        log.error("Handle Not Found Exception: {}", e.getMessage());

        var exceptionDto = new ExceptionDto(
                HttpStatus.NOT_FOUND.value(),
                "Not Found Exception",
                request.getRequestURI(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(exceptionDto);
    }

    @ExceptionHandler(exception = {
            MethodArgumentNotValidException.class,
            ConstraintViolationException.class,
            StreamReadException.class,
            HttpMessageNotReadableException.class,
            TypeMismatchException.class,
            MissingRequestHeaderException.class,
            ToManyProductQuantityException.class,
            ToManyProductsForOrderException.class,
    })
    public ResponseEntity<ExceptionDto> handleValidationException(
            Exception e
    ){
        log.error("Handle Validation Exception: {}", e.getMessage());

        var exceptionDto = new ExceptionDto(
                HttpStatus.BAD_REQUEST.value(),
                "Validation Exception",
                request.getRequestURI(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(exceptionDto);
    }

    @ExceptionHandler
    public ResponseEntity<ExceptionDto> handleInternalServerException(
            Exception e
    ){
        log.error("Unhandled exception", e);

        var exceptionDto = new ExceptionDto(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Inner Server Exception",
                request.getRequestURI(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(exceptionDto);
    }

}
