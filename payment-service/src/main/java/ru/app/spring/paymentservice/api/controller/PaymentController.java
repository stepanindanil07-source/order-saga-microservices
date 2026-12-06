package ru.app.spring.paymentservice.api.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.app.spring.paymentservice.api.dto.PaymentRequestDto;
import ru.app.spring.paymentservice.api.dto.PaymentResponseDto;
import ru.app.spring.paymentservice.api.dto.PaymentSearchFilter;
import ru.app.spring.paymentservice.domain.enums.CurrencyType;
import ru.app.spring.paymentservice.domain.service.PaymentService;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
@Slf4j
@Validated
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping()
    public ResponseEntity<PaymentResponseDto> create(
            @RequestHeader("IdempotencyKey") String idempotencyKey,
            @Valid @RequestBody PaymentRequestDto paymentRequestDto
    ) {
        log.info("Create payment api method is avoid with payment request={}", paymentRequestDto);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.create(paymentRequestDto,idempotencyKey));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponseDto> getByPaymentId(
            @Positive @PathVariable("id") Long paymentId
    ) {
        log.info("GetByPaymentId payment api method is avoid with payment id={}", paymentId);

        return ResponseEntity.status(HttpStatus.OK)
                .body(paymentService.getByPaymentId(paymentId));
    }

    @GetMapping("/by-order/{orderId}")
    public ResponseEntity<PaymentResponseDto> getByOrderId(
            @Positive @PathVariable("orderId") Long orderId
    ) {
        log.info("GetByOrderId payment api method is avoid with order id={}", orderId);

        return ResponseEntity.status(HttpStatus.OK)
                .body(paymentService.getByOrderId(orderId));
    }

    @GetMapping()
    public ResponseEntity<List<PaymentResponseDto>> searchAllByFilter(
            @Positive @RequestParam(required = false) Long orderId,

            @Digits(integer = 11, fraction = 2)
            @DecimalMin("0.01")
            @RequestParam(required = false) BigDecimal amount,

            @RequestParam(required = false) CurrencyType currencyType,
            @Positive @Max(25) @RequestParam(required = false) Integer pageSize,
            @PositiveOrZero @RequestParam(required = false) Integer pageNumber

    ) {
        log.info("SearchAllByFilter payment api method is avoid");

        var filter = new PaymentSearchFilter(
                orderId,
                amount,
                currencyType,
                pageSize,
                pageNumber
        );

        return ResponseEntity.status(HttpStatus.OK)
                .body(paymentService.searchAllByFilter(filter));
    }

    @PostMapping("/{id}/refund")
    public ResponseEntity<PaymentResponseDto> refund(
            @PathVariable("id") Long id
    ){
        log.info("Refund payment api method is avoid");

        return  ResponseEntity.status(HttpStatus.OK)
                .body(paymentService.refund(id));
    }
}
