package ru.app.spring.paymentservice.domain.exceptionWorking.exceptionHandler;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import ru.app.spring.paymentservice.domain.exceptionWorking.customException.CannotCreatePaymentException;
import ru.app.spring.paymentservice.domain.exceptionWorking.customException.CannotRefundPaymentException;
import ru.app.spring.paymentservice.domain.exceptionWorking.customException.SameIdempotencyKeyButAnotherBodyException;
import ru.app.spring.paymentservice.domain.exceptionWorking.dto.ExceptionDto;
import ru.app.spring.paymentservice.domain.external.payment.PaymentGatewayTimeoutException;

import java.time.LocalDateTime;

@ControllerAdvice
@Slf4j
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final HttpServletRequest request;

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ExceptionDto> handleNotFound(EntityNotFoundException e) {
        log.warn("Not found: {}", e.getMessage());

        var exceptionDto = new ExceptionDto(
                HttpStatus.NOT_FOUND.value(),
                e.getMessage(),
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exceptionDto);
    }

    @ExceptionHandler(exception = {
            SameIdempotencyKeyButAnotherBodyException.class,
            CannotCreatePaymentException.class,
            CannotRefundPaymentException.class,
    })
    public ResponseEntity<ExceptionDto> handleConflictException(
            Exception e
    ){
      log.error("handleConflict: {}", e.getMessage());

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
            PaymentGatewayTimeoutException.class
    })
    public ResponseEntity<ExceptionDto> handlePaymentGatewayTimeoutException(
            Exception e
    ){
        log.error("handlePaymentGatewayTimeout: {}", e.getMessage());
        var exceptionDto = new ExceptionDto(
                HttpStatus.REQUEST_TIMEOUT.value(),
                "Timeout Exception",
                request.getRequestURI(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.REQUEST_TIMEOUT)
                .body(exceptionDto);
    }
}
