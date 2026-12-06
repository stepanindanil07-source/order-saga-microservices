package ru.app.spring.paymentservice.domain.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.app.spring.paymentservice.domain.kafka.dto.incoming.PaymentRequestedCommandDto;
import ru.app.spring.paymentservice.domain.kafka.dto.incoming.RefundRequestedCommandDto;
import ru.app.spring.paymentservice.domain.service.PaymentCommandHandlerService;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentCommandConsumer {

    private final ObjectMapper objectMapper;
    private final PaymentCommandHandlerService handlerService;

    @KafkaListener(
            topics = "payment-commands",
            containerFactory = "paymentCommandKafkaListenerContainerFactory"
    )
    public void consume(ConsumerRecord<Long, String> record) {

        Long orderId = record.key();
        String payload = record.value();

        log.info("Received payment command for orderId={}", orderId);

        try {
            JsonNode rootNode = objectMapper.readTree(payload);
            JsonNode typeNode = rootNode.get("type");

            if (typeNode == null || !typeNode.isTextual()) {
                log.error("Payment command missing type field: orderId={}", orderId);
                return;
            }

            switch (typeNode.asText()) {

                case "PAYMENT_REQUESTED" -> {
                    PaymentRequestedCommandDto command = objectMapper.treeToValue(rootNode, PaymentRequestedCommandDto.class);
                    handlerService.handlePaymentRequested(command);
                }

                case "REFUND_REQUESTED" -> {
                    RefundRequestedCommandDto command = objectMapper.treeToValue(rootNode, RefundRequestedCommandDto.class);
                    handlerService.handleRefundRequested(command);
                }

                default -> throw new IllegalArgumentException("Unknown payment command type: " + typeNode.asText());
            }

        } catch (Exception e) {
            log.error("Failed to process payment command for orderId={}", orderId, e);
            throw new RuntimeException("Payment command processing failed", e);
        }
    }
}
