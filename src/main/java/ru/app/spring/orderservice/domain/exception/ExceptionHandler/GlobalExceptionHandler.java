package ru.app.spring.orderservice.domain.exception.ExceptionHandler;

import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import ru.app.spring.orderservice.domain.exception.customException.CanNotCancelOrderException;
import ru.app.spring.orderservice.domain.exception.customException.ToMuchProductQuantityException;
import ru.app.spring.orderservice.domain.exception.customException.ToMuchProductsForOrderException;
import ru.app.spring.orderservice.domain.exception.dto.ExceptionDto;

import java.time.LocalDateTime;

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(exception = {
            ToMuchProductQuantityException.class,
            ToMuchProductsForOrderException.class,
            CanNotCancelOrderException.class
    })
    public ResponseEntity<ExceptionDto> handleConflictException(
            Exception e
    ){
        log.error("Handle Conflict", e, e.getMessage());
        var exceptionDto = new ExceptionDto(
                "Conflict Exception",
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
        log.error("Handle NotFoundException", e, e.getMessage());
        var exceptionDto = new ExceptionDto(
                "Not Found Exception",
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(exceptionDto);
    }

    @ExceptionHandler
    public ResponseEntity<ExceptionDto> handleInternalServerException(
            Exception e
    ){
        log.error("Handle Internal Server", e, e.getMessage());
        var exceptionDto = new ExceptionDto(
                "Inner Server Exception",
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(exceptionDto);
    }

}
