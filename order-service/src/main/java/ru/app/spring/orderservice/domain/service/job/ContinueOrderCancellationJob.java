package ru.app.spring.orderservice.domain.service.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.enums.CancellationType;
import ru.app.spring.orderservice.domain.external.enums.ReservationStatus;
import ru.app.spring.orderservice.domain.service.OrderTransactionalService;
import ru.app.spring.orderservice.domain.service.WarehouseGatewayService;

@Service
@Slf4j
@RequiredArgsConstructor
public class ContinueOrderCancellationJob {

    private final OrderRepository orderRepository;
    private final WarehouseGatewayService warehouseGatewayService;
    private final OrderTransactionalService orderTransactionalService;

    @Value("${orders.continue.cancellation.page.size:30}")
    private int continueCancellationPageSize;

    @Value("${orders.continue.cancellation.page.number:0}")
    private int continueCancellationPageNumber;

    @Scheduled(
            fixedDelayString = "${orders.continue.cancellation.job.fixed-delay.ms:10000}"
    )
    public void continueOrderCancellation() {

        Pageable pageable = Pageable.ofSize(continueCancellationPageSize)
                .withPage(continueCancellationPageNumber);

        var entities = orderRepository.findByStatus(OrderStatus.CANCELLING, pageable).getContent();

        for (var order : entities) {

            Long orderId = order.getId();

            try {

                if (order.getCancellationType() == null) {
                    log.warn("Cancellation type is null for orderId={}", orderId);
                    continue;
                }

                if (order.getCancellationType() == CancellationType.RESERVED_TIMEOUT) {

                    releaseReservationAndComplete(orderId);

                }

                else if (order.getCancellationType() == CancellationType.PAID_ORDER_CANCELLATION) {

                    // Payment refund is now handled by Kafka events (PAYMENT_REFUNDED)
                    // This job only releases warehouse reservation after refund confirmation

                    releaseReservationAndComplete(orderId);

                }

                else if (order.getCancellationType() == CancellationType.LATE_PAYMENT_REFUND) {

                    // Late payment refund scenario - also handled via Kafka
                    releaseReservationAndComplete(orderId);

                }

            } catch (RuntimeException e) {
                log.warn("Could not continue cancellation for orderId={}", orderId, e);
            }
        }
    }

    private void releaseReservationAndComplete(Long orderId) {

        var response = warehouseGatewayService.getReservationForOrder(orderId);

        if (response == null || response.reservationStatus() == null) {
            log.warn("Could not get reservation status for orderId={}", orderId);

            return;
        }

        if (response.reservationStatus() == ReservationStatus.ACTIVE) {

            var releaseResponse = warehouseGatewayService.releaseReservationForOrder(orderId);

            if (releaseResponse == null || releaseResponse.reservationStatus() == null) {
                log.warn("Could not get release response for orderId={}", orderId);

                return;
            }

            if (releaseResponse.reservationStatus() != ReservationStatus.RELEASED) {
                log.warn("Reservation is not released yet: orderId={}, status={}", orderId, releaseResponse.reservationStatus());

                return;
            }

        } else if (response.reservationStatus() != ReservationStatus.RELEASED) {

            log.warn("Unexpected reservation status: orderId={}, status={}", orderId, response.reservationStatus());

            return;
        }

        boolean completed =
                orderTransactionalService.completeCancellation(orderId);

        if (completed) {
            log.info("Order cancellation completed: orderId={}", orderId);

        } else {
            log.warn("Could not complete order cancellation: orderId={}", orderId);
        }
    }
}