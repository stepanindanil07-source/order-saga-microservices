package ru.app.spring.paymentservice.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.app.spring.paymentservice.domain.db.repository.PaymentRepository;
import ru.app.spring.paymentservice.domain.enums.PaymentStatus;
import ru.app.spring.paymentservice.domain.enums.PaymentStatusChangeReason;
import ru.app.spring.paymentservice.domain.external.payment.PaymentGateway;

@Service
@Slf4j
@RequiredArgsConstructor
public class RetryCheckingPaymentStatusJob {

    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final PaymentTransactionalService paymentTransactionalService;

    @Value("${payments.payment-status.check.retry.job.page.size:30}")
    private int pageSize;

    @Value("${payments.payment-status.check.retry.job.page.number:0}")
    private int pageNumber;

    @Scheduled(
            fixedDelayString =
                    "${payments.payment-status.check.retry-delay-ms:10000}"
    )
    public void retryCheckingPaymentStatus() {
        Pageable pageable = Pageable.ofSize(pageSize).withPage(pageNumber);

        checkPendingPayments(pageable);
        checkRefundingPayments(pageable);
    }

    private void checkPendingPayments(Pageable pageable) {
        var payments = paymentRepository.findByStatus(PaymentStatus.PENDING, pageable);

        for (var payment : payments.getContent()) {
            Long paymentId = payment.getId();
            Long orderId   = payment.getOrderId();

            try {
                PaymentStatus actualStatus = paymentGateway.checkPaymentStatus(paymentId);

                if (actualStatus == null) {
                    log.warn("Gateway returned null status: paymentId={}", paymentId);
                    continue;
                }

                if (actualStatus == PaymentStatus.PENDING) {
                    log.info("Payment is still pending: paymentId={}", paymentId);
                    continue;
                }

                if (actualStatus == PaymentStatus.SUCCEEDED) {
                    paymentTransactionalService.succeededWithOutbox(
                            paymentId, orderId, PaymentStatusChangeReason.PAYMENT_SUCCEEDED_RECOVERED);
                    log.info("Payment status recovered to SUCCEEDED: paymentId={}", paymentId);

                } else if (actualStatus == PaymentStatus.FAILED) {
                    paymentTransactionalService.failedWithOutbox(
                            paymentId, orderId, PaymentStatusChangeReason.PAYMENT_FAILED_RECOVERED);
                    log.info("Payment status recovered to FAILED: paymentId={}", paymentId);

                } else {
                    log.warn("Unexpected gateway status for pending payment: paymentId={}, status={}",
                            paymentId, actualStatus);
                }

            } catch (RuntimeException e) {
                log.warn("Could not check payment status: paymentId={}", paymentId, e);
            }
        }
    }

    private void checkRefundingPayments(Pageable pageable) {
        var payments = paymentRepository.findByStatus(PaymentStatus.REFUNDING, pageable);

        for (var payment : payments.getContent()) {
            Long paymentId = payment.getId();
            Long orderId   = payment.getOrderId();

            try {
                PaymentStatus actualStatus = paymentGateway.checkPaymentStatus(paymentId);

                if (actualStatus == null) {
                    log.warn("Gateway returned null status while checking refund: paymentId={}", paymentId);
                    continue;
                }

                if (actualStatus == PaymentStatus.REFUNDED) {
                    paymentTransactionalService.refundedWithOutbox(
                            paymentId, orderId, PaymentStatusChangeReason.REFUND_CONFIRMED_RECOVERED);
                    log.info("Refund recovered successfully: paymentId={}", paymentId);
                    continue;
                }

                if (actualStatus == PaymentStatus.REFUND_FAILED) {
                    paymentTransactionalService.refundFailedWithOutbox(
                            paymentId, orderId, PaymentStatusChangeReason.REFUND_FAILED_BY_GATEWAY);
                    log.info("Refund marked REFUND_FAILED on recovery: paymentId={}", paymentId);
                    continue;
                }

                if (actualStatus == PaymentStatus.SUCCEEDED) {
                    PaymentStatus refundStatus = paymentGateway.refund(paymentId);

                    if (refundStatus == PaymentStatus.REFUNDED) {
                        paymentTransactionalService.refundedWithOutbox(
                                paymentId, orderId, PaymentStatusChangeReason.REFUND_CONFIRMED_RECOVERED);
                        log.info("Refund recovered (re-issued): paymentId={}", paymentId);
                    } else if (refundStatus == PaymentStatus.REFUND_FAILED) {
                        paymentTransactionalService.refundFailedWithOutbox(
                                paymentId, orderId, PaymentStatusChangeReason.REFUND_FAILED_BY_GATEWAY);
                        log.info("Refund failed on re-issue: paymentId={}", paymentId);
                    } else {
                        log.info("Refund not confirmed yet: paymentId={}, gatewayStatus={}", paymentId, refundStatus);
                    }
                    continue;
                }

                log.warn("Refund is not resolved: paymentId={}, gatewayStatus={}", paymentId, actualStatus);

            } catch (RuntimeException e) {
                log.warn("Could not recover refund: paymentId={}", paymentId, e);
            }
        }
    }
}

