package ru.app.spring.orderservice.domain.service.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.enums.CancellationType;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.external.enums.ReservationStatus;
import ru.app.spring.orderservice.domain.service.OrderTransactionalService;
import ru.app.spring.orderservice.domain.service.WarehouseGatewayService;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class CancelReservedOrderWithTimeoutAndCancellingOrderJob {

    private final OrderRepository orderRepository;
    private final WarehouseGatewayService warehouseGatewayService;
    private final OrderTransactionalService orderTransactionalService;

    @Value("${orders.cancel.reserved-order.page.size:30}")
    private int reservedOrderCancelPageSize;

    @Value("${orders.cancel.reserved-order.page.number:0}")
    private int reservedOrderCancelPageNumber;

    @Value("${orders.cancel.reserved-order.timeout.seconds.for.released:60}")
    private long reservedOrderCancelTimeoutSeconds;

    @Scheduled(fixedDelayString = "${orders.cancel.reserved-order.job.fixed-delay.ms:10000}")
    private void cancelReservedOrder() {

        LocalDateTime timeout = LocalDateTime.now().minusSeconds(reservedOrderCancelTimeoutSeconds);

        Pageable pageable = Pageable.ofSize(reservedOrderCancelPageSize)
                .withPage(reservedOrderCancelPageNumber);


        var cancellingOrders = orderRepository.findByStatus(OrderStatus.CANCELLING, pageable ).getContent();

        for (var order : cancellingOrders) {
            try {
                releaseReservationAndCancelOrder(order.getId());

            } catch (RuntimeException e) {
                log.warn("Can't continue cancellation for orderId={}", order.getId(), e);
            }
        }

        var reservedOrders = orderRepository.findAllWithReservedStatusTimeout
                (OrderStatus.RESERVED, timeout, pageable);

        for(var order : reservedOrders){

            Long orderId = order.getId();

            try {

                boolean started = orderTransactionalService.beginCancellation(orderId);

                if (!started) {
                    log.info("Could not start cancellation, orderId={}", orderId);
                    continue;
                }

                releaseReservationAndCancelOrder(orderId);

            } catch (RuntimeException e) {
                log.warn("Can't cancel reserved order for orderId={}", orderId, e);
            }
        }
    }



    private void releaseReservationAndCancelOrder(Long orderId) {
        var response = warehouseGatewayService.getReservationForOrder(orderId);

        if (response == null || response.reservationStatus() == null) {
            log.warn("Can't cancel reserved order, order status is null");
            return;
        }

        if (response.reservationStatus() == ReservationStatus.RELEASED) {

            boolean isCanceled = orderTransactionalService.completeCancellation(orderId);

            if (!isCanceled) {
                log.warn("Order couldn’t be cancelled.");
            }

        } else if (response.reservationStatus() == ReservationStatus.ACTIVE) {
            var releaseResponse = warehouseGatewayService.releaseReservationForOrder(orderId);

            if (releaseResponse == null || releaseResponse.reservationStatus() == null) {
                log.warn("Can't cancel reserved order, order status in release response is null");
                return;
            }

            if (releaseResponse.reservationStatus() == ReservationStatus.RELEASED) {

                boolean isCanceled = orderTransactionalService.completeCancellation(orderId);

                if (!isCanceled) {
                    log.warn("Order couldn’t be cancelled.");
                }

            } else {
                log.warn("Reservation is not released yet for orderId={}", orderId);
            }

        } else {
            log.warn("Unexpected reservation status for orderId={}: {}", orderId, response.reservationStatus());
        }
    }
}
