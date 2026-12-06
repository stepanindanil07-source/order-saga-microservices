package ru.app.spring.warehouseservice.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.warehouseservice.domain.db.repository.ProcessedEventEntityRepository;
import ru.app.spring.warehouseservice.domain.external.kafka.incomingDto.OrderCancelledEventDto;
import ru.app.spring.warehouseservice.domain.external.kafka.incomingDto.OrderCreatedEventDto;
import ru.app.spring.warehouseservice.domain.external.kafka.incomingDto.OrderPaidEventDto;

import java.time.Instant;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrdersEventHandler {

    private final ProcessedEventEntityRepository processedEventEntityRepository;
    private final ReservationService reservationService;
    private final WarehouseOutboxService warehouseOutboxService;

    @Transactional
    public void releaseHandle(OrderCancelledEventDto event) {

        int inserted = processedEventEntityRepository.registerEvent(
                event.eventId(),
                event.eventType(),
                event.orderId(),
                Instant.now()
        );

        if (inserted == 0) {
            log.info("Duplicate OrderCancelled event, eventId={}", event.eventId());
            return;
        }

        reservationService.release(event.orderId());
    }

    @Transactional
    public void createHandle(OrderCreatedEventDto event) {

        int inserted = processedEventEntityRepository.registerEvent(
                event.eventId(),
                event.eventType(),
                event.orderId(),
                Instant.now()
        );

        if (inserted == 0) {
            log.info("Duplicate OrderCreated event, eventId={}", event.eventId());
            return;
        }

        var result = reservationService.create(event.orderId(), event.items());

        switch (result.outcome()) {

            case CREATED -> {
                warehouseOutboxService.saveStockReserved(event.orderId());
                log.info("Reservation created successfully, orderId={}", event.orderId());
            }

            case REJECTED -> {
                warehouseOutboxService.saveStockReservationFailed(
                        event.orderId(),
                        result.failureReason(),
                        result.insufficientItems()
                );
                log.warn("Reservation rejected, orderId={}, reason={}",
                        event.orderId(), result.failureReason());
            }

            case ALREADY_EXISTS ->
                log.info("Reservation already exists, orderId={}", event.orderId());
        }
    }

    @Transactional
    public void commitHandle(OrderPaidEventDto event) {

        int inserted = processedEventEntityRepository.registerEvent(
                event.eventId(),
                event.eventType(),
                event.orderId(),
                Instant.now()
        );

        if (inserted == 0) {
            log.info("Duplicate OrderPaid event, eventId={}", event.eventId());
            return;
        }

        reservationService.commit(event.orderId());
    }
}
