package ru.app.spring.paymentservice.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.app.spring.paymentservice.domain.db.entity.PaymentEntity;
import ru.app.spring.paymentservice.domain.enums.CommandProcessingResult;
import ru.app.spring.paymentservice.domain.enums.PaymentStatus;
import ru.app.spring.paymentservice.domain.enums.PaymentStatusChangeReason;
import ru.app.spring.paymentservice.domain.external.payment.PaymentGateway;
import ru.app.spring.paymentservice.domain.kafka.dto.incoming.PaymentRequestedCommandDto;
import ru.app.spring.paymentservice.domain.kafka.dto.incoming.RefundRequestedCommandDto;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentCommandHandlerService {

    private final PaymentTransactionalService paymentTransactionalService;
    private final PaymentGateway paymentGateway;

    /**
     * Handle PAYMENT_REQUESTED command.
     * <p>
     * TX 1: idempotency check + create PENDING payment<br>
     * Gateway call (outside TX)<br>
     * TX 2: PENDING→SUCCEEDED/FAILED + outbox event
     */
    public void handlePaymentRequested(PaymentRequestedCommandDto cmd) {
        log.info("Handling PAYMENT_REQUESTED: orderId={}, amount={}, currency={}",
                cmd.orderId(), cmd.amount(), cmd.currency());

        // TX 1: idempotency + create PENDING
        PaymentEntity payment = paymentTransactionalService.createPendingForCommand(cmd);
        if (payment == null) {
            log.info("Payment request duplicate: eventId={}", cmd.eventId());
            return;
        }

        Long paymentId = payment.getId();
        Long orderId = cmd.orderId();

        // Gateway call (no TX)
        PaymentStatus gatewayResult;
        try {
            gatewayResult = paymentGateway.pay(paymentId, cmd.amount());
        } catch (RuntimeException e) {
            log.error("Gateway pay() threw for paymentId={}: {}", paymentId, e.getMessage(), e);
            // leave PENDING so the retry job can recover it
            return;
        }

        // TX 2: status change + outbox
        if (gatewayResult == PaymentStatus.SUCCEEDED) {
            paymentTransactionalService.succeededWithOutbox(
                    paymentId, orderId, PaymentStatusChangeReason.PAYMENT_SUCCEEDED_BY_GATEWAY);
            log.info("Payment succeeded: paymentId={}, orderId={}", paymentId, orderId);
        } else {
            paymentTransactionalService.failedWithOutbox(
                    paymentId, orderId, PaymentStatusChangeReason.PAYMENT_FAILED_BY_GATEWAY);
            log.info("Payment failed: paymentId={}, orderId={}", paymentId, orderId);
        }
    }

    /**
     * Handle REFUND_REQUESTED command.
     * <p>
     * TX 1: idempotency check + SUCCEEDED→REFUNDING<br>
     * Gateway call (outside TX)<br>
     * TX 2: REFUNDING→REFUNDED/REFUND_FAILED + outbox event
     */
    public void handleRefundRequested(RefundRequestedCommandDto cmd) {
        log.info("Handling REFUND_REQUESTED: orderId={}, paymentId={}",
                cmd.orderId(), cmd.paymentId());

        Long paymentId = cmd.paymentId();
        Long orderId = cmd.orderId();

        // TX 1: idempotency + begin refund
        Boolean began = paymentTransactionalService.beginRefundForCommand(cmd);
        if (began == null) {
            log.info("Refund request duplicate: eventId={}", cmd.eventId());
            return;
        }
        if (!began) {
            // Payment already in a terminal refund state — re-emit the right event
            paymentTransactionalService.reEmitRefundOutbox(paymentId, orderId);
            log.info("Refund request ignored (already terminal): paymentId={}", paymentId);
            return;
        }

        // Gateway call (no TX)
        PaymentStatus gatewayResult;
        try {
            gatewayResult = paymentGateway.refund(paymentId);
        } catch (RuntimeException e) {
            log.error("Gateway refund() threw for paymentId={}: {}", paymentId, e.getMessage(), e);
            // leave REFUNDING so the retry job can recover it
            return;
        }

        // TX 2: status change + outbox
        if (gatewayResult == PaymentStatus.REFUNDED) {
            paymentTransactionalService.refundedWithOutbox(
                    paymentId, orderId, PaymentStatusChangeReason.REFUND_CONFIRMED);
            log.info("Refund succeeded: paymentId={}, orderId={}", paymentId, orderId);
        } else if (gatewayResult == PaymentStatus.REFUND_FAILED) {
            paymentTransactionalService.refundFailedWithOutbox(
                    paymentId, orderId, PaymentStatusChangeReason.REFUND_FAILED_BY_GATEWAY);
            log.info("Refund failed by gateway: paymentId={}, orderId={}", paymentId, orderId);
        } else {
            log.warn("Unexpected gateway refund result: paymentId={}, result={}", paymentId, gatewayResult);
        }
    }
}
