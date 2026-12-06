package ru.app.spring.deliveryservice.domain.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.deliveryservice.domain.db.entity.ShipmentEntity;
import ru.app.spring.deliveryservice.domain.db.entity.ShipmentStatusHistoryEntity;
import ru.app.spring.deliveryservice.domain.db.repository.ProcessedEventRepository;
import ru.app.spring.deliveryservice.domain.db.repository.ShipmentRepository;
import ru.app.spring.deliveryservice.domain.db.repository.ShipmentStatusHistoryRepository;
import ru.app.spring.deliveryservice.domain.enums.ShipmentStatus;
import ru.app.spring.deliveryservice.domain.kafka.dto.OrderCancelledEventDto;
import ru.app.spring.deliveryservice.domain.kafka.dto.OrderPaidEventDto;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final ShipmentStatusHistoryRepository historyRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final DeliveryOutboxService outboxService;

    @Value("${delivery.eta.days:3}")
    private int etaDays;

    /** OrderPaid -> a new shipment in CREATED. Idempotent twice: inbox by eventId and a unique order_id. */
    @Transactional
    public void createForPaidOrder(OrderPaidEventDto event) {
        if (!registerOnce(event.eventId(), event.eventType(), event.orderId())) {
            log.info("Duplicate OrderPaid event, eventId={}", event.eventId());
            return;
        }

        if (shipmentRepository.findByOrderId(event.orderId()).isPresent()) {
            log.info("Shipment already exists for orderId={}", event.orderId());
            return;
        }

        var now = Instant.now();
        var shipment = shipmentRepository.save(ShipmentEntity.builder()
                .orderId(event.orderId())
                .customerId(event.customerId())
                .status(ShipmentStatus.CREATED)
                .eta(LocalDate.now(Clock.systemUTC()).plusDays(etaDays))
                .createdAt(now)
                .updatedAt(now)
                .build());

        saveHistory(shipment.getId(), null, ShipmentStatus.CREATED, now);
        outboxService.saveShipmentEvent(shipment, ShipmentStatus.CREATED);
        log.info("Shipment {} created for orderId={}", shipment.getId(), event.orderId());
    }

    /** OrderCancelled -> cancel the shipment, but only while the courier has not taken it yet. */
    @Transactional
    public void cancelForCancelledOrder(OrderCancelledEventDto event) {
        if (!registerOnce(event.eventId(), event.eventType(), event.orderId())) {
            return;
        }

        shipmentRepository.findByOrderId(event.orderId()).ifPresentOrElse(
                shipment -> {
                    if (!changeStatus(shipment, ShipmentStatus.CREATED, ShipmentStatus.CANCELLED)) {
                        log.warn("Shipment for orderId={} is {}, cannot cancel", event.orderId(), shipment.getStatus());
                    }
                },
                () -> log.info("No shipment for cancelled orderId={}", event.orderId())
        );
    }

    /**
     * Moves a shipment one step forward. Status change, history row and outbox event
     * are written in one transaction; returns false if someone else already moved it.
     */
    @Transactional
    public boolean advance(Long shipmentId, ShipmentStatus from, ShipmentStatus to) {
        var shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new EntityNotFoundException("Shipment not found, id=" + shipmentId));
        return changeStatus(shipment, from, to);
    }

    @Transactional(readOnly = true)
    public ShipmentEntity getById(Long id) {
        return shipmentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Shipment not found, id=" + id));
    }

    @Transactional(readOnly = true)
    public ShipmentEntity getByOrderId(Long orderId) {
        return shipmentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new EntityNotFoundException("Shipment not found for orderId=" + orderId));
    }

    @Transactional(readOnly = true)
    public List<ShipmentStatusHistoryEntity> getHistory(Long shipmentId) {
        return historyRepository.findByShipmentIdOrderById(shipmentId);
    }

    private boolean changeStatus(ShipmentEntity shipment, ShipmentStatus from, ShipmentStatus to) {
        var now = Instant.now();

        if (shipmentRepository.changeStatusIfCurrent(shipment.getId(), from, to, now) != 1) {
            return false;
        }

        shipment.setStatus(to);
        saveHistory(shipment.getId(), from, to, now);
        outboxService.saveShipmentEvent(shipment, to);
        log.info("Shipment {} (orderId={}) {} -> {}", shipment.getId(), shipment.getOrderId(), from, to);
        return true;
    }

    private boolean registerOnce(java.util.UUID eventId, String eventType, Long orderId) {
        return processedEventRepository.registerEvent(eventId, eventType, orderId, Instant.now()) == 1;
    }

    private void saveHistory(Long shipmentId, ShipmentStatus from, ShipmentStatus to, Instant at) {
        historyRepository.save(ShipmentStatusHistoryEntity.builder()
                .shipmentId(shipmentId)
                .fromStatus(from)
                .toStatus(to)
                .changedAt(at)
                .build());
    }

}
