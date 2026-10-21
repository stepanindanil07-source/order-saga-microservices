package ru.app.spring.orderservice.domain.exception.exceptionHandler;

import com.fasterxml.jackson.core.JsonParseException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import ru.app.spring.orderservice.domain.exception.customException.CanNotCancelOrderException;
import ru.app.spring.orderservice.domain.exception.customException.ToManyProductQuantityException;
import ru.app.spring.orderservice.domain.exception.customException.ToManyProductsForOrderException;
import ru.app.spring.orderservice.domain.exception.dto.ExceptionDto;

import java.time.LocalDateTime;

@ControllerAdvice
@Slf4j
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final HttpServletRequest request;

    @ExceptionHandler(exception = {
            CanNotCancelOrderException.class
    })
    public ResponseEntity<ExceptionDto> handleConflictException(
            Exception e
    ){
        log.error("Handle Conflict", e.getMessage());
        var exceptionDto = new ExceptionDto(
                HttpStatus.CONFLICT.value(),
                "Conflict Exception",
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
        log.error("Handle NotFoundException", e.getMessage());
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
            JsonParseException.class,
            TypeMismatchException.class,
            MissingRequestHeaderException.class,
            ToManyProductQuantityException.class,
            ToManyProductsForOrderException.class,
    })
    public ResponseEntity<ExceptionDto> handleValidationException(
            Exception e
    ){
        log.error("Handle ValidationException", e.getMessage());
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
        log.error("Handle Internal Server", e.getMessage());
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
