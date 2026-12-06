package ru.app.spring.orderservice.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.orderservice.domain.db.entity.OrderOutboxEventEntity;
import ru.app.spring.orderservice.domain.db.repository.OrderOutboxEventRepository;
import ru.app.spring.orderservice.domain.enums.OutboxStatus;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderOutboxTransactionalService {

    private final OrderOutboxEventRepository orderOutboxEventRepository;

    @Transactional
    public List<OrderOutboxEventEntity> findBatchForPublishing(int batchSize){
        var entities = orderOutboxEventRepository.findBatchForPublishing(batchSize);

        Instant lockedUntil = Instant.now().plusSeconds(90);

        for (var entity : entities) {
            entity.setStatus(OutboxStatus.PROCESSING);
            entity.setAttemptCount(entity.getAttemptCount() + 1);
            entity.setLockedUntil(lockedUntil);
        }

        orderOutboxEventRepository.saveAll(entities);

        return entities;
    }

    @Transactional
    public boolean markSent(Long id) {

        int isChanged = orderOutboxEventRepository.markSent(
                id,
                OutboxStatus.PROCESSING,
                OutboxStatus.SENT,
                Instant.now()
        );

        if (isChanged == 0) {
            log.warn("Could not mark outbox event as SENT, id={}", id);
        }

        return isChanged == 1;
    }
}
