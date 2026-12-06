package ru.app.spring.orderservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.db.repository.ProcessedEventEntityRepository;
import ru.app.spring.orderservice.domain.enums.InboxEventType;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.external.kafka.incomingDto.ShipmentEventDto;
import ru.app.spring.orderservice.domain.service.DeliveryEventHandlerService;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliveryEventHandlerServiceTest {

    @Mock
    private ProcessedEventEntityRepository processedEventRepository;
    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private DeliveryEventHandlerService handler;

    @Test
    void dispatched_movesPaidOrderToShipped() {
        newEvent();

        handler.handle(event(InboxEventType.SHIPMENT_DISPATCHED));

        verify(orderRepository).changeStatusIfCurrent(42L, OrderStatus.PAID, OrderStatus.SHIPPED, false);
    }

    @Test
    void delivered_movesShippedOrderToDelivered() {
        newEvent();

        handler.handle(event(InboxEventType.SHIPMENT_DELIVERED));

        verify(orderRepository).changeStatusIfCurrent(42L, OrderStatus.SHIPPED, OrderStatus.DELIVERED, false);
    }

    @Test
    void duplicateEvent_isSkipped() {
        when(processedEventRepository.registerEvent(any(), anyString(), anyLong(), any())).thenReturn(0);

        handler.handle(event(InboxEventType.SHIPMENT_DISPATCHED));

        verify(orderRepository, never()).changeStatusIfCurrent(anyLong(), any(), any(), anyBoolean());
    }

    @Test
    void shipmentCreated_doesNotChangeOrderStatus() {
        newEvent();

        handler.handle(event(InboxEventType.SHIPMENT_CREATED));

        verify(orderRepository, never()).changeStatusIfCurrent(anyLong(), any(), any(), anyBoolean());
    }

    private void newEvent() {
        when(processedEventRepository.registerEvent(any(), anyString(), anyLong(), any())).thenReturn(1);
    }

    private static ShipmentEventDto event(InboxEventType type) {
        return new ShipmentEventDto(UUID.randomUUID(), type, 42L, 7L, type.name(),
                LocalDate.now(), Instant.now(), 1);
    }
}
