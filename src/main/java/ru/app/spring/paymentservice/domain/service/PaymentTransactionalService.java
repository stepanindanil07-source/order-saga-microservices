package ru.app.spring.paymentservice.domain.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.paymentservice.domain.db.entity.PaymentEntity;
import ru.app.spring.paymentservice.domain.db.entity.PaymentStatusHistoryEntity;
import ru.app.spring.paymentservice.domain.db.repository.PaymentRepository;
import ru.app.spring.paymentservice.domain.enums.PaymentStatus;
import ru.app.spring.paymentservice.domain.enums.PaymentStatusChangeReason;

@Service
@RequiredArgsConstructor
public class PaymentTransactionalService {

    private final PaymentRepository paymentRepository;
    private final PaymentStatusHistoryService paymentStatusHistoryService;

    @Transactional
    public PaymentEntity savePending(PaymentEntity paymentEntity) {

        paymentEntity.setStatus(PaymentStatus.PENDING);

        var savedEntity = paymentRepository.save(paymentEntity);

        paymentStatusHistoryService.recordTransition(
                savedEntity.getId(),
                null,
                PaymentStatus.PENDING,
                PaymentStatusChangeReason.PAYMENT_CREATED
        );

        return savedEntity;
    }

    @Transactional
    public boolean changeStatusToFailed(Long id, PaymentStatusChangeReason reason) {
        int updated = paymentRepository.changeStatusIfCurrent(
                id,
                PaymentStatus.PENDING,
                PaymentStatus.FAILED
        );
        if (updated != 1) {
            return false;
        }

        paymentStatusHistoryService.recordTransition(
                id,
                PaymentStatus.PENDING,
                PaymentStatus.SUCCEEDED,
                reason
        );

        return true;
    }

    @Transactional
    public boolean changeStatusToSucceeded(Long id, PaymentStatusChangeReason reason) {
        int updated =  paymentRepository.changeStatusIfCurrent(
                id,
                PaymentStatus.PENDING,
                PaymentStatus.SUCCEEDED
        );

        if (updated != 1) {
            return false;
        }

        paymentStatusHistoryService.recordTransition(
                id,
                PaymentStatus.PENDING,
                PaymentStatus.SUCCEEDED,
                reason
        );

        return true;
    }

    @Transactional
    public boolean completeRefund(Long id, PaymentStatusChangeReason reason) {
        int updated = paymentRepository.changeStatusIfCurrent(
                id,
                PaymentStatus.REFUNDING,
                PaymentStatus.REFUNDED
        );

        if (updated != 1) {
            return false;
        }

        paymentStatusHistoryService.recordTransition(
                id,
                PaymentStatus.REFUNDING,
                PaymentStatus.REFUNDED,
                reason
        );

        return true;
    }

    @Transactional(readOnly = true)
    public boolean statusIsRefunded(Long id) {
        return paymentRepository.existsByIdAndStatus(
                id,
                PaymentStatus.REFUNDED
        );
    }

    @Transactional(readOnly = true)
    public boolean statusIsSucceeded(Long id) {
        return paymentRepository.existsByIdAndStatus(
                id,
                PaymentStatus.SUCCEEDED
        );
    }

    @Transactional
    public boolean beginRefund(Long id, PaymentStatusChangeReason reason) {
        int updated = paymentRepository.changeStatusIfCurrent(
                id,
                PaymentStatus.SUCCEEDED,
                PaymentStatus.REFUNDING
        );

        if (updated != 1) {
            return false;
        }

        paymentStatusHistoryService.recordTransition(
                id,
                PaymentStatus.SUCCEEDED,
                PaymentStatus.REFUNDING,
                reason
        );

        return true;
    }




}
