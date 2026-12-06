package ru.app.spring.orderservice.domain.service.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.errors.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.app.spring.orderservice.domain.db.entity.OrderOutboxEventEntity;
import ru.app.spring.orderservice.domain.enums.OutboxEventType;
import ru.app.spring.orderservice.domain.service.OrderOutboxTransactionalService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
@RequiredArgsConstructor
public class OutboxPublisherJob {

    private final OrderOutboxTransactionalService orderOutboxTransactionalService;
    private final KafkaTemplate<Long, String> kafkaTemplate;

    @Value("${orders.outbox.publishing.batch.size:30}")
    private int outboxPublishingBatchSize;

    @Value("${orders.outbox.publishing.timeout.seconds:65}")
    private long outboxPublishingTimeoutSeconds;

    @Scheduled(fixedDelayString = "${orders.outbox.publishing.job.fixed-delay.ms:10000}" )
    public void publishEvent() {

        var outboxEntities =
                orderOutboxTransactionalService.findBatchForPublishing(
                        outboxPublishingBatchSize
                );

        if (outboxEntities.isEmpty()) {
            return;
        }

        List<PendingPublication> pendingPublications = new ArrayList<>();

        for (var outboxEntity : outboxEntities) {

            try {
                String topic = getTopicForEventType(outboxEntity.getEventType());

                CompletableFuture<SendResult<Long, String>> future =
                        kafkaTemplate.send(
                                topic,
                                outboxEntity.getOrderId(),
                                outboxEntity.getPayload()
                        );

                pendingPublications.add(
                        new PendingPublication(outboxEntity, future));

            } catch (RuntimeException e) {
                log.error("Could not send event to Kafka: eventId={}", outboxEntity.getEventId(), e);
            }
        }

        for (var publication : pendingPublications) {

            var outboxEntity = publication.outboxEntity();

            try {
                var sendResult = publication.future().get(
                        outboxPublishingTimeoutSeconds,
                        TimeUnit.SECONDS
                );

                var metadata = sendResult.getRecordMetadata();

                log.info(
                        "Event successfully sent: eventId={}, topic={}, partition={}, offset={}",
                        outboxEntity.getEventId(),
                        metadata.topic(),
                        metadata.partition(),
                        metadata.offset()
                );

                boolean markedSent =
                        orderOutboxTransactionalService.markSent(
                                outboxEntity.getId()
                        );

                if (!markedSent) {
                    log.warn("Event was sent to Kafka but could not be marked SENT: eventId={}",
                            outboxEntity.getEventId());
                }

            } catch (ExecutionException e) {

                log.error("Kafka publishing failed: eventId={}",
                        outboxEntity.getEventId(), e.getCause()
                );

            } catch (TimeoutException e) {

                log.error(
                        "Kafka publishing timeout: eventId={}",
                        outboxEntity.getEventId(), e
                );

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();

                log.warn(
                        "Kafka publishing interrupted: eventId={}",
                        outboxEntity.getEventId(), e
                );

                return;

            } catch (RuntimeException | java.util.concurrent.TimeoutException e) {

                log.error(
                        "Could not finish publishing event: eventId={}",
                        outboxEntity.getEventId(), e
                );
            }
        }
    }

    private String getTopicForEventType(OutboxEventType eventType) {
        return switch (eventType) {
            case ORDER_CREATED, ORDER_CANCELED, ORDER_PAID -> "order-events";
            case PAYMENT_REQUESTED, REFUND_REQUESTED -> "payment-commands";
        };
    }

    private record PendingPublication(
            OrderOutboxEventEntity outboxEntity,
            CompletableFuture<SendResult<Long, String>> future
    ) {
    }
}