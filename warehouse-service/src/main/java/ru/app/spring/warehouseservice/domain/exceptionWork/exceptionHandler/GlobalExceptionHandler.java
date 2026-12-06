package ru.app.spring.warehouseservice.domain.exceptionWork.exceptionHandler;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.UnexpectedTypeException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import ru.app.spring.warehouseservice.domain.exceptionWork.customException.AddStockForDeactivatedProductException;
import ru.app.spring.warehouseservice.domain.exceptionWork.customException.CanNotCreateReservationsForNotActiveProduct;
import ru.app.spring.warehouseservice.domain.exceptionWork.customException.DuplicateSkuException;
import ru.app.spring.warehouseservice.domain.exceptionWork.customException.ReservationAlreadyReleasedException;
import ru.app.spring.warehouseservice.domain.exceptionWork.customException.InsufficientStockException;
import ru.app.spring.warehouseservice.domain.exceptionWork.customException.ValueAlreadySetException;
import ru.app.spring.warehouseservice.domain.exceptionWork.dto.ErrorResponseDto;
import ru.app.spring.warehouseservice.domain.exceptionWork.dto.InsufficientStockExceptionResponseDto;

import java.time.LocalDateTime;

@ControllerAdvice
@Slf4j
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final HttpServletRequest request;

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponseDto> handleEntityNotFoundException(
            EntityNotFoundException e
    ) {
        log.error("Handle EntityNotFoundExeption: {}", e.getMessage());

        var errorDTO = new ErrorResponseDto(
                HttpStatus.NOT_FOUND.value(),
                "Entity not found",
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(errorDTO);
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<InsufficientStockExceptionResponseDto> handleInsufficientStockException(
            InsufficientStockException e
    ){
        log.error("Handle InsufficientStockException: {}", e.getMessage());

        var errorDTO = new InsufficientStockExceptionResponseDto(
                HttpStatus.CONFLICT.value(),
                "Insufficient stock",
                request.getRequestURI(),
                LocalDateTime.now(),
                e.getInsufficientItems()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(errorDTO);
    }

    @ExceptionHandler(ValueAlreadySetException.class)
    public ResponseEntity<ErrorResponseDto> handleBadRequest(
            IllegalStateException e
    ) {
        log.error("Handle BadRequest: {}", e.getMessage());

        var errorDTO = new ErrorResponseDto(
                HttpStatus.CONFLICT.value(),
                "Value already set",
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(errorDTO);
    }

    @ExceptionHandler(exception = {
            AddStockForDeactivatedProductException.class,
            CanNotCreateReservationsForNotActiveProduct.class,
            ReservationAlreadyReleasedException.class
    })
    public ResponseEntity<ErrorResponseDto> handleBusinessConflict(
            RuntimeException e
    ) {
        log.warn("Business rule violated: {}", e.getMessage());

        var errorDTO = new ErrorResponseDto(
                HttpStatus.CONFLICT.value(),
                e.getMessage(),
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(errorDTO);
    }

    @ExceptionHandler(exception = {
            DuplicateSkuException.class,
    })
    public ResponseEntity<ErrorResponseDto> handleDuplicateSkuException(
            Exception e
    ) {
        log.error("Handle DuplicateSkuException: {}", e.getMessage());

        var errorDTO = new ErrorResponseDto(
                HttpStatus.CONFLICT.value(),
                "Duplicate sku",
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(errorDTO);
    }

    @ExceptionHandler(exception = {
            MethodArgumentNotValidException.class,
            ConstraintViolationException.class,
            DataIntegrityViolationException.class,
            UnexpectedTypeException.class
    })
    public ResponseEntity<ErrorResponseDto> handleSpringException(
            Exception e
    ){
        log.error("Handle Valid: {}", e.getMessage());

        var errorDTO = new ErrorResponseDto(
                HttpStatus.BAD_REQUEST.value(),
                "Not valid Date",
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorDTO);
    }


    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDto> handleGenericException(
            Exception e
    ) {
        log.error("Unhandled exception", e);

        var errorDTO = new ErrorResponseDto(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Internal server error",
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorDTO);
    }
}