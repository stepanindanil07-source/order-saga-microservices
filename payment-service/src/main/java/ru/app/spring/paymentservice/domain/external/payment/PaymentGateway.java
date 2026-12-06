package ru.app.spring.paymentservice.domain.external.payment;

import ru.app.spring.paymentservice.domain.db.entity.PaymentEntity;
import ru.app.spring.paymentservice.domain.enums.PaymentStatus;

import java.math.BigDecimal;

public interface PaymentGateway {
    PaymentStatus pay(Long paymentId, BigDecimal amount);

    PaymentStatus checkPaymentStatus(Long paymentId);

    PaymentStatus refund(Long paymentId);
}

