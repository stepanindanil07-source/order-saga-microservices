package ru.app.spring.orderservice.domain.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.orderservice.api.dto.OrderResponseDto;
import ru.app.spring.orderservice.domain.db.entity.OrderEntity;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.exception.customException.CanNotCancelOrderException;
import ru.app.spring.orderservice.domain.mapper.OrderMapper;

import java.time.LocalDateTime;

@RequiredArgsConstructor
@Service
@Slf4j
public class OrderTransactionalService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;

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
        return orderRepository.changeStatusIfCurrent(
                id,
                OrderStatus.RESERVING,
                OrderStatus.RESERVED,
                false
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
                OrderStatus.CANCELLED,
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
}
