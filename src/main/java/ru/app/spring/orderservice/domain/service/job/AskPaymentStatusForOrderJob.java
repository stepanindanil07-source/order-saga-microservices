package ru.app.spring.orderservice.domain.service.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.external.dto.PaymentServiceDro.PaymentStatus;
import ru.app.spring.orderservice.domain.service.OrderTransactionalService;
import ru.app.spring.orderservice.domain.service.PaymentGatewayService;
import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class AskPaymentStatusForOrderJob {

    private final OrderRepository orderRepository;
    private final PaymentGatewayService paymentGatewayService;

    private final OrderTransactionalService orderTransactionalService;

    @Value("${orders.ask.payment.status.for.order.job.page.size:30}")
    private int askPaymentStatusForOrderJobPageSize;

    @Value("${orders.ask.payment-status.for.order.job.page.number:0}")
    private int askPaymentStatusForOrderJobPageNumber;

    @Value("${orders.payment-pending.timeout.seconds.for.check-payment-status:60}")
    private long orderPaymentPendingTimeoutSecondsForCheckPaymentStatus;

    @Scheduled(fixedDelayString = "${orders.payment-status.check.delay.ms:10000}")
    public void checkPaymentStatusForOrder() {

        Pageable pageable = Pageable.ofSize(askPaymentStatusForOrderJobPageSize)
                .withPage(askPaymentStatusForOrderJobPageNumber);

        LocalDateTime timeout = LocalDateTime.now()
                .minusSeconds(orderPaymentPendingTimeoutSecondsForCheckPaymentStatus);

        var orderEntities = orderRepository.findAllWithPaymentPendingStatusTimeout(
                OrderStatus.PAYMENT_PENDING, timeout, pageable).getContent();


        for (var orderEntity : orderEntities) {

            try {
                var response = paymentGatewayService.getPaymentByOrderId(orderEntity.getId());

                if (response == null || response.status() == null) {
                    log.warn("PaymentService returned empty response: orderId={}", orderEntity.getId());
                    continue;
                }

                orderTransactionalService.setPaymentId(orderEntity.getId(), response.orderId());

                if (response.status() == PaymentStatus.SUCCEEDED) {
                    boolean markedPaid = orderTransactionalService.markPaid(orderEntity.getId());

                    if (!markedPaid) {
                        var actualOrder = orderRepository.findById(orderEntity.getId());

                        if (actualOrder.isEmpty() || actualOrder.get().getStatus() != OrderStatus.PAID) {
                            log.warn("Could not mark order as PAID, id={}", orderEntity.getId());                        }
                    }

                } else if (response.status() == PaymentStatus.FAILED) {
                    boolean restored = orderTransactionalService.
                            returnToReservedAfterPaymentFailure(orderEntity.getId());

                    if (!restored) {
                        var actualOrder = orderRepository.findById(orderEntity.getId());

                        if (actualOrder.isEmpty() || actualOrder.get().getStatus() != OrderStatus.RESERVED) {
                            log.warn("Could not restore order after failed payment, id={}", orderEntity.getId());
                        }
                    }

                } else if (response.status() == PaymentStatus.PENDING) {
                    log.info("Payment is still pending: orderId={}", orderEntity.getId());

                } else {
                    log.warn("Unexpected payment status: orderId={}, status={}", orderEntity.getId(), response.status());
                }

            } catch (RuntimeException e) {
                log.warn("Could not check payment status for orderId={}", orderEntity.getId(), e);
            }
        }
    }
}
