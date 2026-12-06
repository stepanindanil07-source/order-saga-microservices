package ru.app.spring.deliveryservice.domain.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.deliveryservice.domain.db.entity.DeliveryOutboxEventEntity;
import ru.app.spring.deliveryservice.domain.db.entity.ShipmentEntity;
import ru.app.spring.deliveryservice.domain.db.repository.DeliveryOutboxEventRepository;
import ru.app.spring.deliveryservice.domain.enums.OutboxEventType;
import ru.app.spring.deliveryservice.domain.enums.OutboxStatus;
import ru.app.spring.deliveryservice.domain.enums.ShipmentStatus;
import ru.app.spring.deliveryservice.domain.kafka.dto.ShipmentEventDto;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeliveryOutboxService {

    private final DeliveryOutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    /** Must run inside the transaction that changed the shipment status (transactional outbox). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void saveShipmentEvent(ShipmentEntity shipment, ShipmentStatus newStatus) {
        var type = OutboxEventType.forStatus(newStatus);

        var event = new ShipmentEventDto(
                UUID.randomUUID(),
                type,
                shipment.getOrderId(),
                shipment.getId(),
                newStatus,
                shipment.getEta(),
                Instant.now(),
                1
        );

        outboxEventRepository.save(DeliveryOutboxEventEntity.builder()
                .eventId(event.eventId())
                .eventType(type)
                .orderId(shipment.getOrderId())
                .payload(objectMapper.writeValueAsString(event))
                .status(OutboxStatus.NEW)
                .attemptCount(0)
                .build());
    }

    @Transactional
    public void markSent(Long id) {
        outboxEventRepository.markSent(id, OutboxStatus.NEW, OutboxStatus.SENT, Instant.now());
    }
}
