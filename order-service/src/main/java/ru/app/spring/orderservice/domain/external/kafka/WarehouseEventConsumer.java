package ru.app.spring.orderservice.domain.external.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.StockReservationFailedEventDto;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.StockReservedEventDto;
import ru.app.spring.orderservice.domain.service.WarehouseReservationResultService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class WarehouseEventConsumer {

    private final ObjectMapper objectMapper;
    private final WarehouseReservationResultService resultService;

    @KafkaListener(
            topics = "warehouse-events",
            containerFactory = "warehouseEventKafkaListenerContainerFactory"
    )
    public void consume(ConsumerRecord<Long, String> record) {
        try {
            JsonNode json = objectMapper.readTree(record.value());

            JsonNode typeNode = json.get("eventType");

            if (typeNode == null || typeNode.isNull()) {
                throw new IllegalArgumentException("Warehouse event has no type");
            }

            switch (typeNode.asString()) {

                case "STOCK_RESERVED" -> {
                    StockReservedEventDto event =
                            objectMapper.treeToValue(
                                    json,
                                    StockReservedEventDto.class
                            );

                    resultService.handleStockReserved(event);
                }

                case "STOCK_RESERVATION_FAILED" -> {
                    StockReservationFailedEventDto event =
                            objectMapper.treeToValue(
                                    json,
                                    StockReservationFailedEventDto.class
                            );

                    resultService.handleStockReservationFailed(event);
                }

                default -> throw new IllegalArgumentException("Unknown warehouse event type: " + typeNode.asString());
            }
        } catch (tools.jackson.core.JacksonException e) {
            throw new RuntimeException("Failed to deserialize warehouse event: " + record.value(), e);
        }
    }
}