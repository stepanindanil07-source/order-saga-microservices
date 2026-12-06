package ru.app.spring.orderservice.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.db.repository.ProcessedEventEntityRepository;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.ShipmentEventDto;

import java.time.Instant;

/**
 * Moves the order along with its shipment: PAID -> SHIPPED -> DELIVERED.
 * The status never goes back: an event that arrives out of order is ignored and logged.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DeliveryEventHandlerService {

    private final ProcessedEventEntityRepository processedEventEntityRepository;
    private final OrderRepository orderRepository;

    @Transactional
    public void handle(ShipmentEventDto event) {
        int inserted = processedEventEntityRepository.registerEvent(
                event.eventId(),
                event.eventType().name(),
                event.orderId(),
                Instant.now()
        );

        if (inserted == 0) {
            log.info("Duplicate delivery event, eventId={}", event.eventId());
            return;
        }

        switch (event.eventType()) {
            case SHIPMENT_DISPATCHED -> move(event, OrderStatus.PAID, OrderStatus.SHIPPED);
            case SHIPMENT_DELIVERED -> move(event, OrderStatus.SHIPPED, OrderStatus.DELIVERED);
            case SHIPMENT_CREATED, SHIPMENT_CANCELLED ->
                    log.info("Shipment {} for orderId={} is {}", event.shipmentId(), event.orderId(), event.status());
            default -> log.warn("Unexpected delivery event type {}", event.eventType());
        }
    }

    private void move(ShipmentEventDto event, OrderStatus from, OrderStatus to) {
        int changed = orderRepository.changeStatusIfCurrent(event.orderId(), from, to, false);

        if (changed == 1) {
            log.info("Order {} {} -> {} (shipment {})", event.orderId(), from, to, event.shipmentId());
        } else {
            log.warn("Order {} is not in {}, event {} ignored", event.orderId(), from, event.eventType());
        }
    }
}
