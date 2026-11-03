package ru.app.spring.orderservice.domain.service.job;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.service.OrderTransactionalService;
import ru.app.spring.orderservice.domain.service.WarehouseGatewayService;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReservationReleaseRetryJob {

    private final OrderRepository orderRepository;
    private final WarehouseGatewayService warehouseGatewayService;
    private final OrderTransactionalService orderTransactionalService;

    @Value("${orders.reservation.release.retry.job.page.size:30}")
    private int reservationReleaseRetryJobPageSize;

    @Value("${orders.reservation.release.retry.job.page.number:0}")
    private int reservationReleaseRetryJobPageNumber;

    @Scheduled(fixedDelayString = "${orders.reservation-release.retry-delay-ms:10000}")
    public void retryPendingReservationReleases() {

        Pageable pageable = Pageable.ofSize(reservationReleaseRetryJobPageSize).withPage(reservationReleaseRetryJobPageNumber);

        var pendingOrders =
                orderRepository.findByStatusAndReservationReleasePendingTrue(OrderStatus.CANCELLED,pageable);

        for (var order : pendingOrders.getContent()) {
            Long orderId = order.getId();

            try {
                warehouseGatewayService.releaseReservationForOrder(orderId);

                orderTransactionalService.markReleased(orderId);

                log.info("Reservation successfully released for orderId={}", orderId);

            } catch (ResourceAccessException | HttpServerErrorException | CallNotPermittedException e) {

                log.warn("Reservation release still pending for orderId={}", orderId, e);

            } catch (RuntimeException e) {
                log.error("Unexpected error while releasing reservation for orderId={}", orderId, e);
            }
        }
    }
}