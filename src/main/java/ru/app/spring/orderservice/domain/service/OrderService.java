package ru.app.spring.orderservice.domain.service;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.app.spring.orderservice.api.dto.OrderRequestDto;
import ru.app.spring.orderservice.api.dto.OrderResponseDto;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.exception.customException.CanNotCancelOrderException;
import ru.app.spring.orderservice.domain.mapper.OrderMapper;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderRepository orderRepository;

    public OrderResponseDto create(OrderRequestDto orderRequestDto) {
        log.info("Create order with request: {}", orderRequestDto);
        var orderEntity = orderMapper.toEntity(orderRequestDto);
        orderEntity.setStatus(OrderStatus.CREATED);
        return orderMapper.toDto(orderRepository.save(orderEntity));
    }


    public OrderResponseDto getById(@Positive Long id) {
        log.info("Get order with id: {}", id);
        var savedEntity = orderRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Order with id " + id + " not found")
        );
        return orderMapper.toDto(savedEntity);
    }

    public OrderResponseDto cancelOrder(@Positive Long id) {
        log.info("Cancel order with id: {}", id);
        var orderEntity = orderRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Order with id " + id + " not found")
        );

        if(!orderEntity.getStatus().equals(OrderStatus.CREATED)){
            throw new CanNotCancelOrderException("Can not cancel order with id " + id);
        }

        orderEntity.setStatus(OrderStatus.CANCELLED);
        return orderMapper.toDto(orderRepository.save(orderEntity));
    }
}
