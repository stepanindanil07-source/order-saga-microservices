package ru.app.spring.orderservice.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.app.spring.orderservice.domain.enums.PaymentEventProcessingResult;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.PaymentFailedEventDto;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.PaymentRefundedEventDto;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.PaymentSucceededEventDto;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.RefundFailedEventDto;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentEventHandlerService {

    private final OrderTransactionalService orderTransactionalService;

    public void handlePaymentSucceeded(PaymentSucceededEventDto event) {
        log.info("Handling PAYMENT_SUCCEEDED: orderId={}, paymentId={}", event.orderId(), event.paymentId());

        var result = orderTransactionalService.confirmPaymentSucceededFromPaymentService(event);

        switch (result) {
            case APPLIED -> log.info("Payment succeeded applied: orderId={}", event.orderId());
            case DUPLICATE -> log.info("Payment succeeded event duplicate: eventId={}", event.eventId());
            case IGNORED -> log.warn("Payment succeeded ignored (order not in expected state): orderId={}", event.orderId());
            case LATE_PAYMENT_REFUND_REQUESTED -> log.info("Late payment detected, refund requested: orderId={}", event.orderId());
        }
    }

    public void handlePaymentFailed(PaymentFailedEventDto event) {
        log.info("Handling PAYMENT_FAILED: orderId={}, paymentId={}", event.orderId(), event.paymentId());

        var result = orderTransactionalService.handlePaymentFailedFromPaymentService(event);

        switch (result) {
            case APPLIED -> log.info("Payment failure handled: orderId={}", event.orderId());
            case DUPLICATE -> log.info("Payment failed event duplicate: eventId={}", event.eventId());
            case IGNORED -> log.warn("Payment failed ignored (order not in expected state): orderId={}", event.orderId());
            case LATE_PAYMENT_REFUND_REQUESTED -> {
                // Should not happen for PAYMENT_FAILED
            }
        }
    }

    public void handlePaymentRefunded(PaymentRefundedEventDto event) {
        log.info("Handling PAYMENT_REFUNDED: orderId={}, paymentId={}", event.orderId(), event.paymentId());

        var result = orderTransactionalService.confirmPaymentRefundedFromPaymentService(event);

        switch (result) {
            case APPLIED -> log.info("Payment refunded applied: orderId={}", event.orderId());
            case DUPLICATE -> log.info("Payment refunded event duplicate: eventId={}", event.eventId());
            case IGNORED -> log.warn("Payment refunded ignored (order not in expected state): orderId={}", event.orderId());
            case LATE_PAYMENT_REFUND_REQUESTED -> {
                // Should not happen for PAYMENT_REFUNDED
            }
        }
    }

    public void handleRefundFailed(RefundFailedEventDto event) {
        log.info("Handling REFUND_FAILED: orderId={}, paymentId={}", event.orderId(), event.paymentId());

        var result = orderTransactionalService.handleRefundFailedFromPaymentService(event);

        switch (result) {
            case APPLIED -> log.info("Refund failure handled: orderId={}", event.orderId());
            case DUPLICATE -> log.info("Refund failed event duplicate: eventId={}", event.eventId());
            case IGNORED -> log.warn("Refund failed ignored (order not in expected state): orderId={}", event.orderId());
            case LATE_PAYMENT_REFUND_REQUESTED -> {
                // Should not happen for REFUND_FAILED
            }
        }
    }
}
