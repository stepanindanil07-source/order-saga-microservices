package ru.app.spring.warehouseservice.domain.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.warehouseservice.domain.db.entity.WarehouseOutboxEventEntity;
import ru.app.spring.warehouseservice.domain.db.repository.WarehouseOutboxEventRepository;
import ru.app.spring.warehouseservice.domain.enums.OutboxStatus;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WarehouseOutboxTransactionalService {

    private final WarehouseOutboxEventRepository outboxEventRepository;

    @Transactional(readOnly = true)
    public List<WarehouseOutboxEventEntity> findBatchForPublishing(int batchSize) {
        return outboxEventRepository.findForPublishing(OutboxStatus.NEW, Instant.now(), batchSize);
    }

    @Transactional
    public boolean markSent(Long id) {
        return outboxEventRepository.markSent(id, OutboxStatus.NEW, OutboxStatus.SENT, Instant.now()) == 1;
    }
}
