package ru.app.spring.paymentservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.app.spring.paymentservice.domain.enums.PaymentStatus;
import ru.app.spring.paymentservice.domain.external.payment.FakePaymentGateway;
import ru.app.spring.paymentservice.domain.external.payment.PaymentGatewayTimeoutException;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FakePaymentGatewayTest {

    private FakePaymentGateway gateway;

    @BeforeEach
    void setUp() {
        gateway = new FakePaymentGateway();
    }

    @Test
    void pay_regularAmount_succeeds() {
        assertThat(gateway.pay(1L, new BigDecimal("100.00"))).isEqualTo(PaymentStatus.SUCCEEDED);
    }

    @Test
    void pay_amountEndingWith99Cents_isDeclined() {
        assertThat(gateway.pay(1L, new BigDecimal("100.99"))).isEqualTo(PaymentStatus.FAILED);
    }

    @Test
    void pay_samePaymentIdTwice_returnsSameResultWithoutSecondCharge() {
        gateway.pay(1L, new BigDecimal("100.00"));

        assertThat(gateway.pay(1L, new BigDecimal("100.00"))).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(gateway.refund(1L)).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void pay_samePaymentIdWithAnotherAmount_isRefused() {
        gateway.pay(1L, new BigDecimal("100.00"));

        assertThatThrownBy(() -> gateway.pay(1L, new BigDecimal("200.00")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void pay_amountEndingWith13Cents_timesOutButMoneyIsCharged() {
        assertThatThrownBy(() -> gateway.pay(1L, new BigDecimal("100.13")))
                .isInstanceOf(PaymentGatewayTimeoutException.class);

        // the charge went through: asking for the status later shows it
        assertThat(gateway.checkPaymentStatus(1L)).isEqualTo(PaymentStatus.SUCCEEDED);
    }

    @Test
    void refund_twice_refundsOnlyOnce() {
        gateway.pay(1L, new BigDecimal("100.00"));

        assertThat(gateway.refund(1L)).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(gateway.refund(1L)).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void refund_amountEndingWith66Cents_isRejected() {
        gateway.pay(1L, new BigDecimal("100.66"));

        assertThat(gateway.refund(1L)).isEqualTo(PaymentStatus.REFUND_FAILED);
    }

    @Test
    void refund_ofFailedPayment_isNotAllowed() {
        gateway.pay(1L, new BigDecimal("100.99"));

        assertThatThrownBy(() -> gateway.refund(1L)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void pay_nonPositiveAmount_isRefused() {
        assertThatThrownBy(() -> gateway.pay(1L, BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
    }
}
