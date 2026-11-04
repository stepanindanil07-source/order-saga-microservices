package ru.app.spring.orderservice.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.orderservice.domain.db.entity.OrderEntity;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.enums.CancellationType;
import ru.app.spring.orderservice.domain.enums.OrderStatus;

import java.time.LocalDateTime;

@RequiredArgsConstructor
@Service
@Slf4j
public class OrderTransactionalService {

    private final OrderRepository orderRepository;

    @Transactional
    public OrderEntity createAndSaveOrder(OrderEntity entity) {
        return orderRepository.save(entity);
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
        return orderRepository.changeStatusIfCurrent(
                id,
                OrderStatus.CREATED,
                OrderStatus.CANCELLED,
                false
        ) == 1;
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
        return orderRepository.changeStatusIfCurrent(
                id,
                OrderStatus.CANCELLED,
                OrderStatus.CANCELLED,
                false
        ) == 1;
    }

    @Transactional
    public boolean markCancelled(Long id) {
        return orderRepository.changeStatusIfCurrent(
                id,
                OrderStatus.RESERVING,
                OrderStatus.CANCELLED,
                false
        ) == 1;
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
        return orderRepository.changeStatusIfCurrent(
                id,
                OrderStatus.CANCELLING,
                OrderStatus.CANCELLED,
                false
        ) == 1;
    }

    @Transactional
    public boolean setPaymentId(Long id, Long paymentId) {
        return orderRepository.setPaymentId(
                id,
                paymentId
        ) == 1;
    }

    @Transactional
    public boolean markReleasePendingFalse(Long id) {
        return orderRepository.markReleasePendingFalse(
                id,
                false
        ) == 1;
    }


}
