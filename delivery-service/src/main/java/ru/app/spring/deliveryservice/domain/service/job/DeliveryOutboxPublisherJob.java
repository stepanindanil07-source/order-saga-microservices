package ru.app.spring.deliveryservice.domain.service.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.app.spring.deliveryservice.domain.db.entity.DeliveryOutboxEventEntity;
import ru.app.spring.deliveryservice.domain.db.repository.DeliveryOutboxEventRepository;
import ru.app.spring.deliveryservice.domain.enums.OutboxStatus;
import ru.app.spring.deliveryservice.domain.kafka.KafkaConfiguration;
import ru.app.spring.deliveryservice.domain.service.DeliveryOutboxService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Sends NEW outbox events to delivery-events and marks them SENT after the broker ack. */
@Component
@RequiredArgsConstructor
@Slf4j
public class DeliveryOutboxPublisherJob {

    private final DeliveryOutboxEventRepository outboxEventRepository;
    private final DeliveryOutboxService outboxService;
    private final KafkaTemplate<Long, String> deliveryEventKafkaTemplate;

    @Value("${delivery.outbox.publishing.batch.size:30}")
    private int batchSize;

    @Value("${delivery.outbox.publishing.timeout.seconds:65}")
    private long publishTimeoutSeconds;

    @Scheduled(fixedDelayString = "${delivery.outbox.publishing.job.fixed-delay.ms:3000}")
    public void publishEvents() {
        var events = outboxEventRepository.findForPublishing(OutboxStatus.NEW, batchSize);
        if (events.isEmpty()) {
            return;
        }

        List<Pending> pending = new ArrayList<>();
        for (var event : events) {
            try {
                pending.add(new Pending(event, deliveryEventKafkaTemplate.send(
                        KafkaConfiguration.DELIVERY_EVENTS_TOPIC, event.getOrderId(), event.getPayload())));
            } catch (RuntimeException e) {
                log.error("Could not send event to Kafka: eventId={}", event.getEventId(), e);
            }
        }

        for (var p : pending) {
            try {
                p.future().get(publishTimeoutSeconds, TimeUnit.SECONDS);
                outboxService.markSent(p.event().getId());
                log.info("Event published: eventId={}, type={}", p.event().getEventId(), p.event().getEventType());
            } catch (ExecutionException | TimeoutException e) {
                log.error("Failed to publish event: eventId={}", p.event().getEventId(), e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private record Pending(DeliveryOutboxEventEntity event, CompletableFuture<SendResult<Long, String>> future) {
    }
}
