package ru.app.spring.orderservice.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.orderservice.api.dto.OrderItemDto;
import ru.app.spring.orderservice.domain.external.kafka.outgoingDto.OrderCancelledEventDto;
import ru.app.spring.orderservice.domain.external.kafka.outgoingDto.OrderCreatedEventDto;
import ru.app.spring.orderservice.domain.external.kafka.outgoingDto.OrderPaidEventDto;
import ru.app.spring.orderservice.domain.external.kafka.outgoingDto.PaymentRequestedCommandDto;
import ru.app.spring.orderservice.domain.external.kafka.outgoingDto.RefundRequestedCommandDto;
import ru.app.spring.orderservice.domain.db.entity.OrderEntity;
import ru.app.spring.orderservice.domain.db.entity.OrderOutboxEventEntity;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.db.repository.OrderOutboxEventRepository;
import ru.app.spring.orderservice.domain.db.repository.ProcessedEventEntityRepository;
import ru.app.spring.orderservice.domain.enums.*;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.PaymentFailedEventDto;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.PaymentRefundedEventDto;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.PaymentSucceededEventDto;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.RefundFailedEventDto;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.StockReservationFailedEventDto;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.StockReservedEventDto;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;

@RequiredArgsConstructor
@Service
@Slf4j
public class OrderTransactionalService {

    private final OrderRepository orderRepository;
    private final OrderOutboxEventRepository orderOutboxEventRepository;
    private final ObjectMapper objectMapper;
    private final ProcessedEventEntityRepository processedEventEntityRepository;

    @Transactional
    public OrderEntity createOrderCreatedEventAndSaveOrder(OrderEntity entity) {

        var savedEntity = orderRepository.save(entity);

        List<OrderItemDto> items = new ArrayList<>();

        for (var item : savedEntity.getItems()) {
            items.add( new OrderItemDto(
                    item.getProductId(),
                    item.getQuantity()));
        }

        var event = new OrderCreatedEventDto(
                UUID.randomUUID(),
                OutboxEventType.ORDER_CREATED,
                savedEntity.getId(),
                items,
                Instant.now(),
                1
        );

        String payload;

        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (JacksonException e) {
            throw new IllegalStateException(
                    "Could not serialize OrderCreatedEvent for orderId=" + savedEntity.getId(), e
            );
        }

        var outboxEntity = OrderOutboxEventEntity.builder()
                .eventId(event.eventId())
                .orderId(savedEntity.getId())
                .payload(payload)
                .eventType(OutboxEventType.ORDER_CREATED)
                .status(OutboxStatus.NEW)
                .attemptCount(0)
                .build();

        orderOutboxEventRepository.save(outboxEntity);


        return savedEntity;
    }

    @Transactional
    public boolean startReservation(Long id) {
        return orderRepository.startReservationIfCreated(
                id,
                OrderStatus.CREATED,
                OrderStatus.RESERVING,
                false,
                LocalDateTime.now()
        ) == 1;
    }

    @Transactional
    public boolean markReserved(Long id) {
        return orderRepository.markReserved(
                id,
                OrderStatus.RESERVING,
                OrderStatus.RESERVED,
                false,
                LocalDateTime.now()
        ) == 1;
    }

    @Transactional
    public boolean markRejected(Long id) {
        return orderRepository.changeStatusIfCurrent(
                id,
                OrderStatus.RESERVING,
                OrderStatus.REJECTED,
                false
        ) == 1;
    }

    @Transactional
    public boolean cancelIfCreated(Long id) {
        var isChange =  orderRepository.changeStatusIfCurrent(
                id,
                OrderStatus.CREATED,
                OrderStatus.CANCELLED,
                false
        );

        if (isChange != 1){
            return false;
        }

        saveOrderCancelledEvent(id);

        return true;
    }

    @Transactional
    public boolean cancelIfReserved(Long id) {
        return orderRepository.changeStatusIfCurrent(
                id,
                OrderStatus.RESERVED,
                OrderStatus.CANCELLING,
                true
        ) == 1;
    }

    @Transactional
    public boolean markReleased(Long id) {
        var isChange =  orderRepository.changeStatusIfCurrent(
                id,
                OrderStatus.CANCELLED,
                OrderStatus.CANCELLED,
                false
        );

        if (isChange != 1){
            return false;
        }

        saveOrderCancelledEvent(id);

        return true;
    }

    @Transactional
    public boolean markCancelled(Long id) {
        var isChange = orderRepository.changeStatusIfCurrent(
                id,
                OrderStatus.RESERVING,
                OrderStatus.CANCELLED,
                false
        );

        if (isChange != 1){
            return false;
        }

        saveOrderCancelledEvent(id);

        return true;

    }

    @Transactional
    public boolean markPaid(Long id) {
        return orderRepository.changeStatusToPaidAndClearPaymentPendingAt(
                id,
                OrderStatus.PAYMENT_PENDING,
                OrderStatus.PAID,
                false
        ) == 1;
    }

    @Transactional
    public boolean markPaymentPending(Long id) {
        return orderRepository.markPaymentPending(
                id,
                OrderStatus.RESERVED,
                OrderStatus.PAYMENT_PENDING,
                false,
                LocalDateTime.now()
        ) == 1;
    }

    @Transactional
    public boolean returnToReservedAfterPaymentFailure(Long id) {
        return orderRepository.changeStatusToReservedAndClearPaymentPendingAt(
                id,
                OrderStatus.PAYMENT_PENDING,
                OrderStatus.RESERVED,
                false,
                LocalDateTime.now()
        ) == 1;
    }

    @Transactional
    public boolean beginCancellation(Long id) {
        return orderRepository.changeStatusToCancelling(
                id,
                OrderStatus.RESERVED,
                OrderStatus.CANCELLING,
                false,
                CancellationType.RESERVED_TIMEOUT
        ) == 1;
    }

    @Transactional
    public boolean beginPaidOrderCancellation(Long id) {
        return orderRepository.changeStatusToCancelling(
                id,
                OrderStatus.PAID,
                OrderStatus.CANCELLING,
                false,
                CancellationType.PAID_ORDER_CANCELLATION
        ) == 1;
    }

    @Transactional
    public boolean completeCancellation(Long id) {
        var isChange = orderRepository.changeStatusIfCurrent(
                id,
                OrderStatus.CANCELLING,
                OrderStatus.CANCELLED,
                false
        );

        if (isChange != 1){
            return false;
        }

        saveOrderCancelledEvent(id);

        return true;
    }

    @Transactional
    public boolean setPaymentId(Long id, Long paymentId) {
        return orderRepository.setPaymentId(
                id,
                paymentId
        ) == 1;
    }

    @Transactional
    public WarehouseEventProcessingResult confirmReservedFromWarehouse(StockReservedEventDto event) {

        int inserted = processedEventEntityRepository.registerEvent(
                event.eventId(),
                event.eventType().name(),
                event.orderId(),
                Instant.now()
        );

        if (inserted == 0) {
            return WarehouseEventProcessingResult.DUPLICATE;
        }

        int changed = orderRepository.changeStatusIfCurrent(
                event.orderId(),
                OrderStatus.CREATED,
                OrderStatus.RESERVED,
                false
        );

        if (changed != 1) {
            return WarehouseEventProcessingResult.IGNORED;
        }

        return WarehouseEventProcessingResult.APPLIED;
    }

    @Transactional
    public WarehouseEventProcessingResult rejectOrderFromWarehouse(StockReservationFailedEventDto event) {

        int inserted = processedEventEntityRepository.registerEvent(
                event.eventId(),
                event.eventType().name(),
                event.orderId(),
                Instant.now()
        );

        if (inserted == 0) {
            return WarehouseEventProcessingResult.DUPLICATE;
        }

        int changed = orderRepository.changeStatusIfCurrent(
                event.orderId(),
                OrderStatus.CREATED,
                OrderStatus.REJECTED,
                false
        );

        if (changed != 1) {
            return WarehouseEventProcessingResult.IGNORED;
        }

        return WarehouseEventProcessingResult.APPLIED;
    }


    @Transactional
    public void savePaymentRequestedEvent(Long orderId, java.math.BigDecimal amount,
                                          CurrencyType currencyType, String idempotencyKey) {

        var event = new PaymentRequestedCommandDto(
                UUID.randomUUID(),
                OutboxEventType.PAYMENT_REQUESTED,
                orderId,
                amount,
                currencyType,
                idempotencyKey,
                Instant.now(),
                1
        );

        String payload;
        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (JacksonException e) {
            throw new IllegalStateException(
                    "Could not serialize PaymentRequestedCommand for orderId=" + orderId, e
            );
        }

        var outboxEntity = OrderOutboxEventEntity.builder()
                .eventId(event.eventId())
                .orderId(orderId)
                .payload(payload)
                .eventType(OutboxEventType.PAYMENT_REQUESTED)
                .status(OutboxStatus.NEW)
                .attemptCount(0)
                .build();

        orderOutboxEventRepository.save(outboxEntity);
    }

    @Transactional
    public void saveRefundRequestedEvent(Long orderId, Long paymentId) {

        var event = new RefundRequestedCommandDto(
                UUID.randomUUID(),
                OutboxEventType.REFUND_REQUESTED,
                orderId,
                paymentId,
                Instant.now(),
                1
        );

        String payload;
        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (JacksonException e) {
            throw new IllegalStateException(
                    "Could not serialize RefundRequestedCommand for orderId=" + orderId, e
            );
        }

        var outboxEntity = OrderOutboxEventEntity.builder()
                .eventId(event.eventId())
                .orderId(orderId)
                .payload(payload)
                .eventType(OutboxEventType.REFUND_REQUESTED)
                .status(OutboxStatus.NEW)
                .attemptCount(0)
                .build();

        orderOutboxEventRepository.save(outboxEntity);
    }

    @Transactional
    public PaymentEventProcessingResult confirmPaymentSucceededFromPaymentService(PaymentSucceededEventDto event) {

        int inserted = processedEventEntityRepository.registerEvent(
                event.eventId(),
                event.type().name(),
                event.orderId(),
                Instant.now()
        );

        if (inserted == 0) {
            return PaymentEventProcessingResult.DUPLICATE;
        }

        // Order must be in PAYMENT_PENDING to apply normally
        int changed = orderRepository.changeStatusToPaidAndClearPaymentPendingAt(
                event.orderId(),
                OrderStatus.PAYMENT_PENDING,
                OrderStatus.PAID,
                false
        );

        if (changed == 1) {
            // Also persist paymentId
            orderRepository.setPaymentId(event.orderId(), event.paymentId());
            saveOrderPaidEvent(event.orderId());
            return PaymentEventProcessingResult.APPLIED;
        }

        // Order not in PAYMENT_PENDING — late payment scenario
        var orderOpt = orderRepository.findById(event.orderId());
        if (orderOpt.isEmpty()) {
            return PaymentEventProcessingResult.IGNORED;
        }

        var order = orderOpt.get();

        // If paymentId already set for this same payment — idempotency guard (don't create second refund)
        if (event.paymentId().equals(order.getPaymentId())) {
            log.warn("Late PAYMENT_SUCCEEDED but paymentId already set, skipping refund request: orderId={}, paymentId={}",
                    event.orderId(), event.paymentId());
            return PaymentEventProcessingResult.IGNORED;
        }

        // Set paymentId and emit RefundRequested
        orderRepository.setPaymentId(event.orderId(), event.paymentId());
        saveRefundRequestedEvent(event.orderId(), event.paymentId());

        return PaymentEventProcessingResult.LATE_PAYMENT_REFUND_REQUESTED;
    }

    @Transactional
    public PaymentEventProcessingResult handlePaymentFailedFromPaymentService(PaymentFailedEventDto event) {

        int inserted = processedEventEntityRepository.registerEvent(
                event.eventId(),
                event.type().name(),
                event.orderId(),
                Instant.now()
        );

        if (inserted == 0) {
            return PaymentEventProcessingResult.DUPLICATE;
        }

        int changed = orderRepository.changeStatusToReservedAndClearPaymentPendingAt(
                event.orderId(),
                OrderStatus.PAYMENT_PENDING,
                OrderStatus.RESERVED,
                false,
                LocalDateTime.now()
        );

        if (changed != 1) {
            return PaymentEventProcessingResult.IGNORED;
        }

        return PaymentEventProcessingResult.APPLIED;
    }

    @Transactional
    public PaymentEventProcessingResult confirmPaymentRefundedFromPaymentService(PaymentRefundedEventDto event) {

        int inserted = processedEventEntityRepository.registerEvent(
                event.eventId(),
                event.type().name(),
                event.orderId(),
                Instant.now()
        );

        if (inserted == 0) {
            return PaymentEventProcessingResult.DUPLICATE;
        }

        // Complete cancellation: CANCELLING -> CANCELLED
        int changed = orderRepository.changeStatusIfCurrent(
                event.orderId(),
                OrderStatus.CANCELLING,
                OrderStatus.CANCELLED,
                false
        );

        if (changed != 1) {
            return PaymentEventProcessingResult.IGNORED;
        }

        saveOrderCancelledEvent(event.orderId());

        return PaymentEventProcessingResult.APPLIED;
    }

    @Transactional
    public PaymentEventProcessingResult handleRefundFailedFromPaymentService(RefundFailedEventDto event) {

        int inserted = processedEventEntityRepository.registerEvent(
                event.eventId(),
                event.type().name(),
                event.orderId(),
                Instant.now()
        );

        if (inserted == 0) {
            return PaymentEventProcessingResult.DUPLICATE;
        }

        int changed = orderRepository.changeStatusIfCurrent(
                event.orderId(),
                OrderStatus.CANCELLING,
                OrderStatus.REFUND_FAILED,
                false
        );

        if (changed != 1) {
            return PaymentEventProcessingResult.IGNORED;
        }

        return PaymentEventProcessingResult.APPLIED;
    }

    private void saveOrderPaidEvent(Long orderId) {

        var order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalStateException("Order not found for OrderPaid event, orderId=" + orderId));

        List<OrderItemDto> items = order.getItems().stream()
                .map(item -> new OrderItemDto(item.getProductId(), item.getQuantity()))
                .toList();

        var event = new OrderPaidEventDto(
                UUID.randomUUID(),
                OutboxEventType.ORDER_PAID,
                orderId,
                order.getCustomerId(),
                items,
                Instant.now(),
                1
        );

        saveOutboxEvent(orderId, event.eventId(), OutboxEventType.ORDER_PAID, event);
    }

    private void saveOutboxEvent(Long orderId, UUID eventId, OutboxEventType type, Object event) {
        String payload;

        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (JacksonException e) {
            throw new IllegalStateException("Could not serialize " + type + " event for orderId=" + orderId, e);
        }

        orderOutboxEventRepository.save(OrderOutboxEventEntity.builder()
                .eventId(eventId)
                .orderId(orderId)
                .payload(payload)
                .eventType(type)
                .status(OutboxStatus.NEW)
                .attemptCount(0)
                .build());
    }

    private void saveOrderCancelledEvent(Long orderId) {

        var event = new OrderCancelledEventDto(
                UUID.randomUUID(),
                OutboxEventType.ORDER_CANCELED,
                orderId,
                Instant.now(),
                1
        );

        String payload;

        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (JacksonException e) {
            throw new IllegalStateException(
                    "Could not serialize OrderCancelledEvent for orderId=" + orderId, e
            );
        }

        var outboxEntity = OrderOutboxEventEntity.builder()
                .eventId(event.eventId())
                .orderId(orderId)
                .payload(payload)
                .eventType(OutboxEventType.ORDER_CANCELED)
                .status(OutboxStatus.NEW)
                .attemptCount(0)
                .build();

        orderOutboxEventRepository.save(outboxEntity);
    }

}
