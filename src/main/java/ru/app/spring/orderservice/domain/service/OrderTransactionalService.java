package ru.app.spring.orderservice.domain.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.orderservice.api.dto.OrderResponseDto;
import ru.app.spring.orderservice.domain.db.entity.OrderEntity;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.mapper.OrderMapper;

import java.time.LocalDateTime;

@RequiredArgsConstructor
@Service
@Slf4j
public class OrderTransactionalService {

    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final OrderMapper orderMapper;

    @Transactional
    public OrderEntity createAndSaveOrder(OrderEntity entity) {

        return orderRepository.save(entity);
    }

    @Transactional
    public OrderResponseDto markRejected(Long id) {
        var entity = orderRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Order not found with id: " + id));

        entity.setStatus(OrderStatus.REJECTED);
        return orderMapper.toDto(orderRepository.save(entity));

    }

    @Transactional
    public OrderResponseDto markReserved(Long id) {
        var entity = orderRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Order not found with id: " + id));

        entity.setStatus(OrderStatus.RESERVED);
        return orderMapper.toDto(orderRepository.save(entity));

    }

    @Transactional
    public OrderEntity cancelOrder(Long id) {
        var entity = orderRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Order not found with id: " + id));
        entity.setStatus(OrderStatus.CANCELLED);
        return orderRepository.save(entity);
    }
}
