package ru.app.spring.deliveryservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.app.spring.deliveryservice.domain.db.repository.DeliveryOutboxEventRepository;
import ru.app.spring.deliveryservice.domain.db.repository.ShipmentRepository;
import ru.app.spring.deliveryservice.domain.enums.OutboxEventType;
import ru.app.spring.deliveryservice.domain.enums.ShipmentStatus;
import ru.app.spring.deliveryservice.domain.kafka.dto.OrderCancelledEventDto;
import ru.app.spring.deliveryservice.domain.kafka.dto.OrderPaidEventDto;
import ru.app.spring.deliveryservice.domain.service.ShipmentService;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.kafka.listener.auto-startup=false",
        "spring.kafka.admin.auto-create=false",
        // the jobs are not part of these tests
        "delivery.progress.job.fixed-delay.ms=3600000",
        "delivery.outbox.publishing.job.fixed-delay.ms=3600000"
})
class ShipmentServiceIntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6");

    static {
        POSTGRES.start();
    }

    private static final AtomicLong ORDER_IDS = new AtomicLong(100);

    @Autowired
    private ShipmentService shipmentService;
    @Autowired
    private ShipmentRepository shipmentRepository;
    @Autowired
    private DeliveryOutboxEventRepository outboxRepository;

    @Test
    void orderPaid_createsShipmentAndOutboxEvent() {
        long orderId = ORDER_IDS.incrementAndGet();

        shipmentService.createForPaidOrder(paid(orderId, UUID.randomUUID()));

        var shipment = shipmentRepository.findByOrderId(orderId).orElseThrow();
        assertThat(shipment.getStatus()).isEqualTo(ShipmentStatus.CREATED);
        assertThat(shipment.getEta()).isNotNull();
        assertThat(outboxRepository.findAll())
                .anyMatch(e -> e.getOrderId() == orderId && e.getEventType() == OutboxEventType.SHIPMENT_CREATED);
    }

    @Test
    void orderPaid_deliveredTwiceOrWithNewEventId_createsOnlyOneShipment() {
        long orderId = ORDER_IDS.incrementAndGet();
        var eventId = UUID.randomUUID();

        shipmentService.createForPaidOrder(paid(orderId, eventId));
        shipmentService.createForPaidOrder(paid(orderId, eventId));            // same event again (inbox)
        shipmentService.createForPaidOrder(paid(orderId, UUID.randomUUID()));  // another event, same order

        assertThat(shipmentRepository.findAll()).filteredOn(s -> s.getOrderId() == orderId).hasSize(1);
    }

    @Test
    void shipment_goesForwardOnly() {
        long orderId = ORDER_IDS.incrementAndGet();
        shipmentService.createForPaidOrder(paid(orderId, UUID.randomUUID()));
        Long id = shipmentRepository.findByOrderId(orderId).orElseThrow().getId();

        assertThat(shipmentService.advance(id, ShipmentStatus.CREATED, ShipmentStatus.DISPATCHED)).isTrue();
        assertThat(shipmentService.advance(id, ShipmentStatus.CREATED, ShipmentStatus.DISPATCHED)).isFalse();
        assertThat(shipmentService.advance(id, ShipmentStatus.DISPATCHED, ShipmentStatus.DELIVERED)).isTrue();

        assertThat(shipmentService.getHistory(id))
                .extracting(h -> h.getToStatus())
                .containsExactly(ShipmentStatus.CREATED, ShipmentStatus.DISPATCHED, ShipmentStatus.DELIVERED);
    }

    @Test
    void orderCancelled_beforeDispatch_cancelsShipment() {
        long orderId = ORDER_IDS.incrementAndGet();
        shipmentService.createForPaidOrder(paid(orderId, UUID.randomUUID()));

        shipmentService.cancelForCancelledOrder(cancelled(orderId));

        assertThat(shipmentRepository.findByOrderId(orderId).orElseThrow().getStatus())
                .isEqualTo(ShipmentStatus.CANCELLED);
    }

    @Test
    void orderCancelled_afterDispatch_keepsShipmentGoing() {
        long orderId = ORDER_IDS.incrementAndGet();
        shipmentService.createForPaidOrder(paid(orderId, UUID.randomUUID()));
        Long id = shipmentRepository.findByOrderId(orderId).orElseThrow().getId();
        shipmentService.advance(id, ShipmentStatus.CREATED, ShipmentStatus.DISPATCHED);

        shipmentService.cancelForCancelledOrder(cancelled(orderId));

        assertThat(shipmentRepository.findById(id).orElseThrow().getStatus()).isEqualTo(ShipmentStatus.DISPATCHED);
    }

    private static OrderPaidEventDto paid(long orderId, UUID eventId) {
        return new OrderPaidEventDto(eventId, "ORDER_PAID", orderId, 7L, Instant.now(), 1);
    }

    private static OrderCancelledEventDto cancelled(long orderId) {
        return new OrderCancelledEventDto(UUID.randomUUID(), "ORDER_CANCELED", orderId, Instant.now(), 1);
    }
}
