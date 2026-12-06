package ru.app.spring.warehouseservice.domain.external.kafka;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.app.spring.warehouseservice.domain.external.kafka.incomingDto.OrderCancelledEventDto;
import ru.app.spring.warehouseservice.domain.external.kafka.incomingDto.OrderCreatedEventDto;
import ru.app.spring.warehouseservice.domain.external.kafka.incomingDto.OrderPaidEventDto;
import ru.app.spring.warehouseservice.domain.service.OrdersEventHandler;

@Component
@RequiredArgsConstructor
public class OrderEventConsumer {

    private final ObjectMapper objectMapper;
    private final OrdersEventHandler resultService;

    @KafkaListener(
            topics = "order-events",
            groupId = "warehouse-service",
            containerFactory = "orderEventKafkaListenerContainerFactory"
    )
    public void consume(ConsumerRecord<Long, String> record) throws JacksonException {

        JsonNode json = objectMapper.readTree(record.value());

        JsonNode typeNode = json.get("eventType");

        if (typeNode == null || typeNode.isNull()) {
            throw new IllegalArgumentException("Warehouse event has no type");
        }

        switch (typeNode.asString()) {

            case "ORDER_CANCELED" -> {
                OrderCancelledEventDto event =
                        objectMapper.treeToValue(json, OrderCancelledEventDto.class);
                resultService.releaseHandle(event);
            }

            case "ORDER_CREATED" -> {
                OrderCreatedEventDto event =
                        objectMapper.treeToValue(json, OrderCreatedEventDto.class);
                resultService.createHandle(event);
            }

            case "ORDER_PAID" -> {
                OrderPaidEventDto event =
                        objectMapper.treeToValue(json, OrderPaidEventDto.class);
                resultService.commitHandle(event);
            }

            default -> throw new IllegalArgumentException(
                    "Unsupported event type: " + typeNode.asString()
            );
        }
    }
}
