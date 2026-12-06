package ru.app.spring.warehouseservice.domain.service.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.app.spring.warehouseservice.domain.db.entity.WarehouseOutboxEventEntity;
import ru.app.spring.warehouseservice.domain.external.kafka.KafkaConfiguration;
import ru.app.spring.warehouseservice.domain.service.WarehouseOutboxTransactionalService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Publishes NEW warehouse outbox events to Kafka and marks them SENT
 * only after the broker has acknowledged the record (at-least-once delivery).
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class WarehouseOutboxPublisherJob {

    private final WarehouseOutboxTransactionalService outboxTransactionalService;
    private final KafkaTemplate<Long, String> warehouseEventKafkaTemplate;

    @Value("${warehouse.outbox.publishing.batch.size:30}")
    private int batchSize;

    @Value("${warehouse.outbox.publishing.timeout.seconds:65}")
    private long publishTimeoutSeconds;

    @Scheduled(fixedDelayString = "${warehouse.outbox.publishing.job.fixed-delay.ms:10000}")
    public void publishEvents() {
        var outboxEntities = outboxTransactionalService.findBatchForPublishing(batchSize);

        if (outboxEntities.isEmpty()) {
            return;
        }

        List<PendingPublication> pendingPublications = new ArrayList<>();

        for (var outboxEntity : outboxEntities) {
            try {
                var future = warehouseEventKafkaTemplate.send(
                        KafkaConfiguration.WAREHOUSE_EVENTS_TOPIC,
                        outboxEntity.getOrderId(),
                        outboxEntity.getPayload()
                );
                pendingPublications.add(new PendingPublication(outboxEntity, future));
            } catch (RuntimeException e) {
                log.error("Could not send event to Kafka: eventId={}", outboxEntity.getEventId(), e);
            }
        }

        for (var pending : pendingPublications) {
            var eventId = pending.outboxEntity().getEventId();
            try {
                pending.future().get(publishTimeoutSeconds, TimeUnit.SECONDS);

                if (outboxTransactionalService.markSent(pending.outboxEntity().getId())) {
                    log.info("Event published: eventId={}, type={}", eventId, pending.outboxEntity().getEventType());
                } else {
                    log.warn("Event sent to Kafka but DB status not updated: eventId={}", eventId);
                }
            } catch (ExecutionException | TimeoutException e) {
                log.error("Failed to publish event: eventId={}", eventId, e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Interrupted while publishing event: eventId={}", eventId, e);
                return;
            }
        }
    }

    private record PendingPublication(
            WarehouseOutboxEventEntity outboxEntity,
            CompletableFuture<SendResult<Long, String>> future
    ) {
    }
}
