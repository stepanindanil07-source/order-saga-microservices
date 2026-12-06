package ru.app.spring.paymentservice.domain.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.paymentservice.domain.db.entity.OutboxEventEntity;
import ru.app.spring.paymentservice.domain.db.entity.PaymentEntity;
import ru.app.spring.paymentservice.domain.db.repository.OutboxEventRepository;
import ru.app.spring.paymentservice.domain.db.repository.PaymentRepository;
import ru.app.spring.paymentservice.domain.db.repository.ProcessedEventRepository;
import ru.app.spring.paymentservice.domain.enums.*;
import ru.app.spring.paymentservice.domain.kafka.dto.incoming.PaymentRequestedCommandDto;
import ru.app.spring.paymentservice.domain.kafka.dto.incoming.RefundRequestedCommandDto;
import ru.app.spring.paymentservice.domain.kafka.dto.outgoing.*;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentTransactionalService {

    private final PaymentRepository paymentRepository;
    private final PaymentStatusHistoryService paymentStatusHistoryService;
    private final ProcessedEventRepository processedEventRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    // ----------------------------------------------------------------
    // Primitive status transitions — used by HTTP path and retry job
    // ----------------------------------------------------------------

    @Transactional
    public PaymentEntity savePending(PaymentEntity paymentEntity) {
        paymentEntity.setStatus(PaymentStatus.PENDING);
        var saved = paymentRepository.save(paymentEntity);
        paymentStatusHistoryService.recordTransition(
                saved.getId(), null, PaymentStatus.PENDING,
                PaymentStatusChangeReason.PAYMENT_CREATED);
        return saved;
    }

    @Transactional
    public boolean changeStatusToSucceeded(Long id, PaymentStatusChangeReason reason) {
        int updated = paymentRepository.changeStatusIfCurrent(
                id, PaymentStatus.PENDING, PaymentStatus.SUCCEEDED);
        if (updated != 1) return false;
        paymentStatusHistoryService.recordTransition(
                id, PaymentStatus.PENDING, PaymentStatus.SUCCEEDED, reason);
        return true;
    }

    /** Fixes the history bug from before: was incorrectly recording PENDING→SUCCEEDED. */
    @Transactional
    public boolean changeStatusToFailed(Long id, PaymentStatusChangeReason reason) {
        int updated = paymentRepository.changeStatusIfCurrent(
                id, PaymentStatus.PENDING, PaymentStatus.FAILED);
        if (updated != 1) return false;
        paymentStatusHistoryService.recordTransition(
                id, PaymentStatus.PENDING, PaymentStatus.FAILED, reason);
        return true;
    }

    @Transactional
    public boolean beginRefund(Long id, PaymentStatusChangeReason reason) {
        int updated = paymentRepository.changeStatusIfCurrent(
                id, PaymentStatus.SUCCEEDED, PaymentStatus.REFUNDING);
        if (updated != 1) return false;
        paymentStatusHistoryService.recordTransition(
                id, PaymentStatus.SUCCEEDED, PaymentStatus.REFUNDING, reason);
        return true;
    }

    @Transactional
    public boolean completeRefund(Long id, PaymentStatusChangeReason reason) {
        int updated = paymentRepository.changeStatusIfCurrent(
                id, PaymentStatus.REFUNDING, PaymentStatus.REFUNDED);
        if (updated != 1) return false;
        paymentStatusHistoryService.recordTransition(
                id, PaymentStatus.REFUNDING, PaymentStatus.REFUNDED, reason);
        return true;
    }

    @Transactional
    public boolean failRefund(Long id, PaymentStatusChangeReason reason) {
        int updated = paymentRepository.changeStatusIfCurrent(
                id, PaymentStatus.REFUNDING, PaymentStatus.REFUND_FAILED);
        if (updated != 1) return false;
        paymentStatusHistoryService.recordTransition(
                id, PaymentStatus.REFUNDING, PaymentStatus.REFUND_FAILED, reason);
        return true;
    }

    @Transactional(readOnly = true)
    public boolean statusIsRefunded(Long id) {
        return paymentRepository.existsByIdAndStatus(id, PaymentStatus.REFUNDED);
    }

    @Transactional(readOnly = true)
    public boolean statusIsSucceeded(Long id) {
        return paymentRepository.existsByIdAndStatus(id, PaymentStatus.SUCCEEDED);
    }

    // ----------------------------------------------------------------
    // TX-1 for Kafka commands: idempotency check + initial state change
    // These are called from PaymentCommandHandlerService (different bean),
    // so the Spring proxy correctly applies the transaction boundary.
    // ----------------------------------------------------------------

    /**
     * Registers the command for idempotency, then finds-or-creates a PENDING payment.
     *
     * @return the PaymentEntity, or null if this is a duplicate event
     */
    @Transactional
    public PaymentEntity createPendingForCommand(PaymentRequestedCommandDto cmd) {
        int inserted = processedEventRepository.registerEvent(
                cmd.eventId(), cmd.type().name(), cmd.orderId(), Instant.now());
        if (inserted == 0) {
            log.info("Duplicate PAYMENT_REQUESTED: eventId={}", cmd.eventId());
            return null;
        }
        return paymentRepository.findByIdempotencyKey(cmd.idempotencyKey())
                .orElseGet(() -> {
                    var entity = PaymentEntity.builder()
                            .orderId(cmd.orderId())
                            .amount(cmd.amount())
                            .currencyType(cmd.currency())
                            .idempotencyKey(cmd.idempotencyKey())
                            .build();
                    return savePending(entity);
                });
    }

    /**
     * Registers the command for idempotency, then transitions SUCCEEDED → REFUNDING.
     *
     * @return true if the transition succeeded,
     *         false if the payment is already in a terminal refund state,
     *         null if this is a duplicate event
     */
    @Transactional
    public Boolean beginRefundForCommand(RefundRequestedCommandDto cmd) {
        int inserted = processedEventRepository.registerEvent(
                cmd.eventId(), cmd.type().name(), cmd.orderId(), Instant.now());
        if (inserted == 0) {
            log.info("Duplicate REFUND_REQUESTED: eventId={}", cmd.eventId());
            return null;
        }
        return beginRefund(cmd.paymentId(), PaymentStatusChangeReason.REFUND_REQUESTED);
    }

    // ----------------------------------------------------------------
    // TX-2 for Kafka commands: status change + outbox write (atomic).
    // Also used by RetryCheckingPaymentStatusJob for recovered statuses.
    // ----------------------------------------------------------------

    @Transactional
    public void succeededWithOutbox(Long paymentId, Long orderId, PaymentStatusChangeReason reason) {
        boolean changed = changeStatusToSucceeded(paymentId, reason);
        if (!changed) {
            log.warn("Could not transition to SUCCEEDED (concurrent update?): paymentId={}", paymentId);
            return;
        }
        saveOutbox(orderId, OutboxEventType.PAYMENT_SUCCEEDED,
                new PaymentSucceededEventDto(UUID.randomUUID(), OutboxEventType.PAYMENT_SUCCEEDED,
                        orderId, paymentId, Instant.now(), 1));
    }

    @Transactional
    public void failedWithOutbox(Long paymentId, Long orderId, PaymentStatusChangeReason reason) {
        boolean changed = changeStatusToFailed(paymentId, reason);
        if (!changed) {
            log.warn("Could not transition to FAILED (concurrent update?): paymentId={}", paymentId);
            return;
        }
        saveOutbox(orderId, OutboxEventType.PAYMENT_FAILED,
                new PaymentFailedEventDto(UUID.randomUUID(), OutboxEventType.PAYMENT_FAILED,
                        orderId, paymentId, Instant.now(), 1));
    }

    @Transactional
    public void refundedWithOutbox(Long paymentId, Long orderId, PaymentStatusChangeReason reason) {
        boolean changed = completeRefund(paymentId, reason);
        if (!changed) {
            log.warn("Could not transition to REFUNDED (concurrent update?): paymentId={}", paymentId);
            return;
        }
        saveOutbox(orderId, OutboxEventType.PAYMENT_REFUNDED,
                new PaymentRefundedEventDto(UUID.randomUUID(), OutboxEventType.PAYMENT_REFUNDED,
                        orderId, paymentId, Instant.now(), 1));
    }

    @Transactional
    public void refundFailedWithOutbox(Long paymentId, Long orderId, PaymentStatusChangeReason reason) {
        boolean changed = failRefund(paymentId, reason);
        if (!changed) {
            log.warn("Could not transition to REFUND_FAILED (concurrent update?): paymentId={}", paymentId);
            return;
        }
        saveOutbox(orderId, OutboxEventType.REFUND_FAILED,
                new RefundFailedEventDto(UUID.randomUUID(), OutboxEventType.REFUND_FAILED,
                        orderId, paymentId, Instant.now(), 1));
    }

    /**
     * Re-emits the appropriate outbox event when the payment is already in a terminal
     * refund state (idempotent re-delivery for the REFUND_REQUESTED command).
     */
    @Transactional
    public void reEmitRefundOutbox(Long paymentId, Long orderId) {
        paymentRepository.findById(paymentId).ifPresent(p -> {
            if (p.getStatus() == PaymentStatus.REFUNDED) {
                saveOutbox(orderId, OutboxEventType.PAYMENT_REFUNDED,
                        new PaymentRefundedEventDto(UUID.randomUUID(), OutboxEventType.PAYMENT_REFUNDED,
                                orderId, paymentId, Instant.now(), 1));
            } else if (p.getStatus() == PaymentStatus.REFUND_FAILED) {
                saveOutbox(orderId, OutboxEventType.REFUND_FAILED,
                        new RefundFailedEventDto(UUID.randomUUID(), OutboxEventType.REFUND_FAILED,
                                orderId, paymentId, Instant.now(), 1));
            }
        });
    }

    // ----------------------------------------------------------------
    // Internal helper — must be called within an active transaction
    // ----------------------------------------------------------------

    private void saveOutbox(Long orderId, OutboxEventType type, Object dto) {
        try {
            String json = objectMapper.writeValueAsString(dto);
            outboxEventRepository.save(OutboxEventEntity.builder()
                    .eventId(UUID.randomUUID())
                    .orderId(orderId)
                    .eventType(type)
                    .payload(json)
                    .build());
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize outbox event: type=" + type, e);
        }
    }
}
