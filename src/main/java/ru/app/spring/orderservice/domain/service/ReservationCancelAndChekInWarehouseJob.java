package ru.app.spring.orderservice.domain.service;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.external.enums.ReservationStatus;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class ReservationCancelAndChekInWarehouseJob {

    private final OrderRepository orderRepository;
    private final WarehouseGatewayService warehouseGatewayService;
    private final OrderTransactionalService orderTransactionalService;

    @Value("${orders.reservation.check.and.canceled.job.page.size:30}")
    private int reservationCheckAndCanceledJobPageSize;

    @Value("${orders.reservation.check.and.canceled.job.page.number:0}")
    private int reservationCheckAndCanceledJobPageNumber;

    @Value("${orders.reservation.timeout.seconds.for.reserving.status:60}")
    private long ordersReservationTimeoutSecondsForReservingStatus;

    @Scheduled(fixedDelayString = "${orders.reservation.check.and.delete.delay.ms:10000}")
    public void retryCheckingAndCanceledReservationForOrder(){

        Pageable pageable = Pageable.ofSize(reservationCheckAndCanceledJobPageSize).withPage(reservationCheckAndCanceledJobPageNumber);

        LocalDateTime timeout = LocalDateTime.now().minusSeconds(ordersReservationTimeoutSecondsForReservingStatus);

        var orders = orderRepository.findByStatusAndReservationStartedAtBefore(OrderStatus.RESERVING, timeout,pageable);

        for (var order : orders.getContent()) {
            Long orderId = order.getId();

            var response = warehouseGatewayService.getReservationForOrder(orderId);

            if(ReservationStatus.RELEASED.equals(response.reservationStatus())){
                orderTransactionalService.markCancelled(orderId);
            }
            else if (ReservationStatus.ACTIVE.equals(response.reservationStatus())) {
                var releaseResponse = warehouseGatewayService.releaseReservationForOrder(orderId);

                if(ReservationStatus.RELEASED.equals(releaseResponse.reservationStatus())){
                    orderTransactionalService.markCancelled(orderId);

                } else {
                    log.warn("Reservation is not released yet for orderId={}", orderId);
                }

            }
            else {
                log.warn("Unexpected reservation status for orderId={}: {}", orderId, response.reservationStatus());
            }

        }
    }
}

