package ru.app.spring.orderservice.domain.external.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.PaymentFailedEventDto;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.PaymentRefundedEventDto;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.PaymentSucceededEventDto;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.RefundFailedEventDto;
import ru.app.spring.orderservice.domain.service.PaymentEventHandlerService;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private final ObjectMapper objectMapper;
    private final PaymentEventHandlerService handlerService;

    @KafkaListener(
            topics = "payment-events",
            containerFactory = "paymentEventKafkaListenerContainerFactory"
    )
    public void consume(ConsumerRecord<Long, String> record) {

        Long orderId = record.key();
        String payload = record.value();

        log.info("Received payment event for orderId={}", orderId);

        try {
            JsonNode rootNode = objectMapper.readTree(payload);
            JsonNode typeNode = rootNode.get("type");

            if (typeNode == null || !typeNode.isTextual()) {
                log.error("Payment event missing type field: orderId={}", orderId);
                return;
            }

            switch (typeNode.asText()) {

                case "PAYMENT_SUCCEEDED" -> {
                    PaymentSucceededEventDto event = objectMapper.treeToValue(rootNode, PaymentSucceededEventDto.class);
                    handlerService.handlePaymentSucceeded(event);
                }

                case "PAYMENT_FAILED" -> {
                    PaymentFailedEventDto event = objectMapper.treeToValue(rootNode, PaymentFailedEventDto.class);
                    handlerService.handlePaymentFailed(event);
                }

                case "PAYMENT_REFUNDED" -> {
                    PaymentRefundedEventDto event = objectMapper.treeToValue(rootNode, PaymentRefundedEventDto.class);
                    handlerService.handlePaymentRefunded(event);
                }

                case "REFUND_FAILED" -> {
                    RefundFailedEventDto event = objectMapper.treeToValue(rootNode, RefundFailedEventDto.class);
                    handlerService.handleRefundFailed(event);
                }

                default -> throw new IllegalArgumentException("Unknown payment event type: " + typeNode.asText());
            }

        } catch (Exception e) {
            log.error("Failed to process payment event for orderId={}", orderId, e);
            throw new RuntimeException("Payment event processing failed", e);
        }
    }
}
