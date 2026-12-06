package ru.app.spring.warehouseservice.domain.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.warehouseservice.domain.db.entity.WarehouseOutboxEventEntity;
import ru.app.spring.warehouseservice.domain.db.repository.WarehouseOutboxEventRepository;
import ru.app.spring.warehouseservice.domain.enums.OutboxEventType;
import ru.app.spring.warehouseservice.domain.enums.OutboxStatus;
import ru.app.spring.warehouseservice.domain.exceptionWork.entity.InsufficientItem;
import ru.app.spring.warehouseservice.domain.external.kafka.eventProcessing.InsufficientItemDto;
import ru.app.spring.warehouseservice.domain.external.kafka.eventProcessing.ReservationFailureReason;
import ru.app.spring.warehouseservice.domain.external.kafka.eventProcessing.StockReservationFailedEventDto;
import ru.app.spring.warehouseservice.domain.external.kafka.eventProcessing.StockReservedEventDto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WarehouseOutboxService {

    private final WarehouseOutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.REQUIRED)
    public void saveStockReserved(Long orderId) {

        var event = new StockReservedEventDto(
                UUID.randomUUID(),
                OutboxEventType.STOCK_RESERVED,
                orderId,
                Instant.now(),
                1
        );

        saveEvent(event.eventId(), OutboxEventType.STOCK_RESERVED, orderId, event);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void saveStockReservationFailed(
            Long orderId,
            ReservationFailureReason reason,
            List<InsufficientItem> insufficientItems
    ) {
        var items = insufficientItems.stream()
                .map(item -> new InsufficientItemDto(
                        item.productId(),
                        item.required(),
                        item.available()
                ))
                .toList();

        var event = new StockReservationFailedEventDto(
                UUID.randomUUID(),
                OutboxEventType.STOCK_RESERVATION_FAILED,
                orderId,
                reason.name(),
                items,
                Instant.now(),
                1
        );

        saveEvent(event.eventId(), OutboxEventType.STOCK_RESERVATION_FAILED, orderId, event);
    }

    private void saveEvent(
            UUID eventId,
            OutboxEventType eventType,
            Long orderId,
            Object event
    ) {
        String payload;

        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Could not serialize warehouse event for orderId=" + orderId, e
            );
        }

        var outboxEntity = WarehouseOutboxEventEntity.builder()
                .eventId(eventId)
                .eventType(eventType)
                .orderId(orderId)
                .payload(payload)
                .status(OutboxStatus.NEW)
                .attemptCount(0)
                .build();

        outboxRepository.save(outboxEntity);
    }
}
