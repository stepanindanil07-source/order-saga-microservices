package ru.app.spring.paymentservice.domain.external.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.app.spring.paymentservice.domain.enums.PaymentStatus;

import java.math.BigDecimal;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;



@Component
@Slf4j
public class FakePaymentGateway implements PaymentGateway {

    private final ConcurrentMap<Long, FakePaymentState> payments =
            new ConcurrentHashMap<>();

    private final AtomicInteger chargeCount = new AtomicInteger();

    private final AtomicInteger refundCount = new AtomicInteger();


    @Override
    public PaymentStatus pay(Long paymentId, BigDecimal amount) {

        if (paymentId == null || paymentId <= 0) {
            throw new IllegalArgumentException(
                    "paymentId must be positive"
            );
        }

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be positive"
            );
        }

        int cents = getCents(amount);

        AtomicBoolean firstCall = new AtomicBoolean(false);

        FakePaymentState payment = payments.computeIfAbsent(
                paymentId,
                id -> {
                    firstCall.set(true);

                    PaymentStatus result;

                    if (cents == 99) {
                        result = PaymentStatus.FAILED;
                    } else {
                        result = PaymentStatus.SUCCEEDED;
                        chargeCount.incrementAndGet();
                    }

                    log.info(
                            "Fake payment processed: paymentId={}, amount={}, status={}",
                            paymentId,
                            amount,
                            result
                    );

                    return new FakePaymentState(amount, result);
                }
        );

        if (payment.amount.compareTo(amount) != 0) {
            throw new IllegalArgumentException(
                    "paymentId " + paymentId
                            + " was already used with another amount"
            );
        }

        if (!firstCall.get()) {
            awaitInitialOperation(payment);
            return payment.chargeStatus;
        }

        try {
            if (cents == 77) {
                sleepFiveSeconds();
            }

            if (cents == 13) {
                throw new PaymentGatewayTimeoutException(
                        "Simulated timeout after successful charge. "
                                + "paymentId=" + paymentId
                );
            }

            return payment.chargeStatus;

        } finally {
            payment.initialOperationCompleted.countDown();
        }
    }


    @Override
    public PaymentStatus checkPaymentStatus(Long paymentId) {

        FakePaymentState payment = getExistingPayment(paymentId);

        awaitInitialOperation(payment);

        log.info(
                "Fake payment status checked: paymentId={}, status={}",
                paymentId,
                payment.currentStatus
        );

        return payment.currentStatus;
    }


    @Override
    public PaymentStatus refund(Long paymentId) {

        FakePaymentState payment = getExistingPayment(paymentId);

        awaitInitialOperation(payment);

        synchronized (payment) {

            if (payment.currentStatus == PaymentStatus.REFUNDED) {
                log.info(
                        "Payment already refunded: paymentId={}",
                        paymentId
                );
                return PaymentStatus.REFUNDED;
            }

            if (payment.currentStatus == PaymentStatus.REFUND_FAILED) {
                log.info(
                        "Payment refund already failed: paymentId={}",
                        paymentId
                );
                return PaymentStatus.REFUND_FAILED;
            }

            if (payment.currentStatus != PaymentStatus.SUCCEEDED) {
                throw new IllegalStateException(
                        "Cannot refund payment " + paymentId
                                + " with status " + payment.currentStatus
                );
            }

            // Rule: if the amount has exactly 66 cents, reject the refund
            if (getCents(payment.amount) == 66) {
                payment.currentStatus = PaymentStatus.REFUND_FAILED;

                log.info(
                        "Fake payment refund rejected (66-cents rule): paymentId={}",
                        paymentId
                );

                return PaymentStatus.REFUND_FAILED;
            }

            payment.currentStatus = PaymentStatus.REFUNDED;

            refundCount.incrementAndGet();

            log.info(
                    "Fake payment refunded: paymentId={}",
                    paymentId
            );

            return PaymentStatus.REFUNDED;
        }
    }



    private FakePaymentState getExistingPayment(Long paymentId) {

        FakePaymentState payment = payments.get(paymentId);

        if (payment == null) {
            throw new IllegalArgumentException(
                    "Payment not found in fake gateway: " + paymentId
            );
        }

        return payment;
    }


    private int getCents(BigDecimal amount) {

        return amount
                .remainder(BigDecimal.ONE)
                .movePointRight(2)
                .intValueExact();
    }


    private void sleepFiveSeconds() {

        try {
            Thread.sleep(5_000);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new PaymentGatewayTimeoutException(
                    "Interrupted while waiting for fake payment response",
                    e
            );
        }
    }


    private void awaitInitialOperation(FakePaymentState payment) {

        try {
            payment.initialOperationCompleted.await();

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new PaymentGatewayTimeoutException(
                    "Interrupted while waiting for payment operation",
                    e
            );
        }
    }



    private static class FakePaymentState {

        private final BigDecimal amount;

        private final PaymentStatus chargeStatus;

        private volatile PaymentStatus currentStatus;

        private final CountDownLatch initialOperationCompleted =
                new CountDownLatch(1);


        private FakePaymentState(
                BigDecimal amount,
                PaymentStatus chargeStatus
        ) {
            this.amount = amount;
            this.chargeStatus = chargeStatus;
            this.currentStatus = chargeStatus;
        }
    }
}
