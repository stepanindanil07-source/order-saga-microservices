package ru.app.spring.deliveryservice.domain.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.app.spring.deliveryservice.domain.kafka.dto.OrderCancelledEventDto;
import ru.app.spring.deliveryservice.domain.kafka.dto.OrderPaidEventDto;
import ru.app.spring.deliveryservice.domain.service.ShipmentService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventConsumer {

    private final ObjectMapper objectMapper;
    private final ShipmentService shipmentService;

    @KafkaListener(
            topics = KafkaConfiguration.ORDER_EVENTS_TOPIC,
            containerFactory = "orderEventKafkaListenerContainerFactory"
    )
    public void consume(ConsumerRecord<Long, String> record) {
        JsonNode json = objectMapper.readTree(record.value());
        JsonNode typeNode = json.get("eventType");

        if (typeNode == null || typeNode.isNull()) {
            log.error("Order event without eventType, skipped: key={}", record.key());
            return;
        }

        switch (typeNode.asString()) {
            case "ORDER_PAID" -> shipmentService.createForPaidOrder(
                    objectMapper.treeToValue(json, OrderPaidEventDto.class));
            case "ORDER_CANCELED" -> shipmentService.cancelForCancelledOrder(
                    objectMapper.treeToValue(json, OrderCancelledEventDto.class));
            // ORDER_CREATED and others are for the warehouse; delivery does not care about them
            default -> log.debug("Order event {} is not relevant for delivery", typeNode.asString());
        }
    }
}
