package ru.app.spring.orderservice.domain.external.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.ShipmentEventDto;
import ru.app.spring.orderservice.domain.service.DeliveryEventHandlerService;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeliveryEventConsumer {

    private final ObjectMapper objectMapper;
    private final DeliveryEventHandlerService handlerService;

    @KafkaListener(
            topics = "delivery-events",
            containerFactory = "deliveryEventKafkaListenerContainerFactory"
    )
    public void consume(ConsumerRecord<Long, String> record) {
        var event = objectMapper.readValue(record.value(), ShipmentEventDto.class);

        if (event.eventType() == null || event.orderId() == null) {
            log.error("Delivery event without eventType or orderId, skipped: key={}", record.key());
            return;
        }

        handlerService.handle(event);
    }
}
