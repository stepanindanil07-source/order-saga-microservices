package ru.app.spring.paymentservice.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.paymentservice.domain.db.entity.OutboxEventEntity;
import ru.app.spring.paymentservice.domain.db.repository.OutboxEventRepository;
import ru.app.spring.paymentservice.domain.enums.OutboxStatus;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxTransactionalService {

    private final OutboxEventRepository outboxEventRepository;

    private static final Duration LOCK_DURATION = Duration.ofMinutes(5);

    @Transactional(readOnly = true)
    public List<OutboxEventEntity> findBatchForPublishing(int batchSize) {
        return outboxEventRepository.findForPublishing(
                OutboxStatus.NEW,
                Instant.now(),
                batchSize
        );
    }

    @Transactional
    public boolean markProcessing(Long id) {
        int updated = outboxEventRepository.markProcessing(
                id,
                OutboxStatus.NEW,
                OutboxStatus.PROCESSING,
                Instant.now().plus(LOCK_DURATION)
        );
        return updated == 1;
    }

    @Transactional
    public boolean markSent(Long id) {
        int updated = outboxEventRepository.markSent(
                id,
                OutboxStatus.NEW,
                OutboxStatus.SENT,
                Instant.now()
        );
        return updated == 1;
    }
}
