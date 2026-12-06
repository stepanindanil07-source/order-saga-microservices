package ru.app.spring.orderservice.domain.external.http.PaymentService;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;
import ru.app.spring.orderservice.domain.external.dto.PaymentServiceDro.PaymentRequestDto;
import ru.app.spring.orderservice.domain.external.dto.PaymentServiceDro.PaymentResponseDto;
import ru.app.spring.orderservice.domain.external.dto.WarehouseDto.ProductResponseDto;

@HttpExchange(
        accept = "application/json",
        contentType = "application/json",
        url = "/payments"
)
public interface PaymentServiceHttpClient {

    @PostExchange()
    PaymentResponseDto pay(
            @RequestHeader("IdempotencyKey") String idempotencyKey,
            @RequestBody PaymentRequestDto paymentRequest
    );

    @GetExchange("/by-order/{orderId}")
    PaymentResponseDto getPaymentByOrderId(
            @PathVariable("orderId") Long orderId
    );


    @PostExchange("/{id}/refund")
    PaymentResponseDto refund(
            @PathVariable("id") Long id
    );


}