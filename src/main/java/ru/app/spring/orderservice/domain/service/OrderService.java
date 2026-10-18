package ru.app.spring.orderservice.domain.service;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.orderservice.api.dto.OrderRequestDto;
import ru.app.spring.orderservice.api.dto.OrderResponseDto;
import ru.app.spring.orderservice.api.dto.OrderSearchFilter;
import ru.app.spring.orderservice.domain.db.entity.OrderEntity;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.exception.customException.CanNotCancelOrderException;
import ru.app.spring.orderservice.domain.mapper.OrderMapper;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderRepository orderRepository;

    @Transactional
    public OrderResponseDto create(OrderRequestDto orderRequestDto) {
        log.info("Create order with request: {}", orderRequestDto);
        var entity = orderMapper.toEntity(orderRequestDto);
        entity.setStatus(OrderStatus.CREATED);

        return orderMapper.toDto(orderRepository.save(entity));
    }


    public OrderResponseDto getById(@Positive Long id) {
        log.info("Get order with id: {}", id);
        var entity = getOrderEntityByIdOrThrowException(id);
        return orderMapper.toDto(entity);
    }

    @Transactional
    public OrderResponseDto cancelOrder(@Positive Long id) {
        log.info("Cancel order with id: {}", id);
        var entity = getOrderEntityByIdOrThrowException(id);

        if(!entity.getStatus().equals(OrderStatus.CREATED)){
            throw new CanNotCancelOrderException("Can not cancel order with id= " + id +
                    " and status= " + entity.getStatus());
        }

        entity.setStatus(OrderStatus.CANCELLED);
        return orderMapper.toDto(orderRepository.save(entity));
    }

    public List<OrderResponseDto> getAllByFilter(OrderSearchFilter filter) {
        log.info("Get all orders with search filter: {}", filter);

        int pageSize = filter.pageSize() != null
                ? filter.pageSize()
                : 10;
        int pageNumber = filter.pageNumber() != null
                ? filter.pageNumber()
                : 0;
        Long customerId = filter.customerId() != null
                ? filter.customerId()
                : null;
        var productsId = filter.productsId() != null
                ? filter.productsId()
                : null;
        var quantity = filter.quantity() != null
                ? filter.quantity()
                : null;
        var status = filter.orderStatus() != null
                ? filter.orderStatus()
                : null;

        var pageable = Pageable.ofSize(pageSize).withPage(pageNumber);


        var pageResult = orderRepository.searchAllByFilter(
                customerId,
                productsId,
                quantity,
                status,
                pageable
        );

        List<OrderEntity> allEntities = pageResult.getContent();

        return allEntities.stream().map(orderMapper::toDto).toList();
    }



    public OrderEntity getOrderEntityByIdOrThrowException(Long id) {
        return orderRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Order with id " + id + " not found")
        );
    }
}
