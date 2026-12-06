package ru.app.spring.orderservice.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.app.spring.orderservice.domain.enums.WarehouseEventProcessingResult;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.StockReservationFailedEventDto;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.StockReservedEventDto;

@Service
@Slf4j
@RequiredArgsConstructor
public class WarehouseReservationResultService {

    private final OrderTransactionalService orderTransactionalService;

    public void handleStockReserved(StockReservedEventDto event) {

        var result = orderTransactionalService.confirmReservedFromWarehouse(event);

        logResult(event.orderId(), result);
    }

    public void handleStockReservationFailed(StockReservationFailedEventDto event) {

        var result = orderTransactionalService.rejectOrderFromWarehouse(event);

        logResult(event.orderId(), result);
    }

    private void logResult(Long orderId, WarehouseEventProcessingResult result) {

        switch (result) {
            case APPLIED ->
                    log.info("Order status successfully updated, orderId={}", orderId);

            case DUPLICATE ->
                    log.debug("Duplicate warehouse event ignored, orderId={}", orderId);

            case IGNORED ->
                    log.warn("Warehouse event ignored due to current order status, orderId={}", orderId);
        }
    }
}