package ru.app.spring.paymentservice.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.app.spring.paymentservice.domain.db.entity.OutboxEventEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
@RequiredArgsConstructor
public class OutboxPublisherJob {

    private final OutboxTransactionalService outboxTransactionalService;
    private final KafkaTemplate<Long, String> kafkaTemplate;

    @Value("${payments.outbox.publishing.batch.size:30}")
    private int outboxPublishingBatchSize;

    @Value("${payments.outbox.publishing.timeout.seconds:65}")
    private long outboxPublishingTimeoutSeconds;

    @Scheduled(fixedDelayString = "${payments.outbox.publishing.job.fixed-delay.ms:10000}")
    public void publishEvent() {

        var outboxEntities = outboxTransactionalService.findBatchForPublishing(outboxPublishingBatchSize);

        if (outboxEntities.isEmpty()) {
            return;
        }

        List<PendingPublication> pendingPublications = new ArrayList<>();

        for (var outboxEntity : outboxEntities) {

            try {
                CompletableFuture<SendResult<Long, String>> future =
                        kafkaTemplate.send(
                                "payment-events",
                                outboxEntity.getOrderId(),
                                outboxEntity.getPayload()
                        );

                pendingPublications.add(new PendingPublication(outboxEntity, future));

            } catch (RuntimeException e) {
                log.error("Could not send event to Kafka: eventId={}", outboxEntity.getEventId(), e);
            }
        }

        for (var pending : pendingPublications) {
            try {
                pending.future.get(outboxPublishingTimeoutSeconds, TimeUnit.SECONDS);

                boolean marked = outboxTransactionalService.markSent(pending.outboxEntity.getId());

                if (marked) {
                    log.info("Event published: eventId={}", pending.outboxEntity.getEventId());
                } else {
                    log.warn("Event sent to Kafka but DB status not updated: eventId={}",
                            pending.outboxEntity.getEventId());
                }

            } catch (ExecutionException | java.util.concurrent.TimeoutException e) {
                log.error("Failed to publish event: eventId={}", pending.outboxEntity.getEventId(), e);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Interrupted while publishing event: eventId={}", pending.outboxEntity.getEventId(), e);
            }
        }
    }

    private record PendingPublication(
            OutboxEventEntity outboxEntity,
            CompletableFuture<SendResult<Long, String>> future
    ) {
    }
}
