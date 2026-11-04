package ru.app.spring.orderservice.domain.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.app.spring.orderservice.domain.external.dto.PaymentServiceDro.PaymentRequestDto;
import ru.app.spring.orderservice.domain.external.dto.PaymentServiceDro.PaymentResponseDto;
import ru.app.spring.orderservice.domain.external.http.PaymentService.PaymentServiceHttpClient;


@Service
@RequiredArgsConstructor
public class PaymentGatewayService {

    private final PaymentServiceHttpClient paymentServiceHttpClient;

    @Retry(name = "paymentService")
    @CircuitBreaker(name = "paymentService")
    public PaymentResponseDto payOrder(
            String idempotencyKey,
            PaymentRequestDto requestForPayDto
    ) {
        return paymentServiceHttpClient.pay(idempotencyKey,requestForPayDto);
    }

    @Retry(name = "paymentService")
    @CircuitBreaker(name = "paymentService")
    public PaymentResponseDto getPaymentByOrderId(
            Long orderId
    ){
        return paymentServiceHttpClient.getPaymentByOrderId(orderId);
    }

    @Retry(name = "paymentService")
    @CircuitBreaker(name = "paymentService" )
    public PaymentResponseDto refund(
            Long paymentId
    ){
        return paymentServiceHttpClient.refund(paymentId);
    }


}
