package ru.app.spring.orderservice.domain.service;

import jakarta.persistence.EntityNotFoundException;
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
import ru.app.spring.orderservice.domain.enums.ProductStatus;
import ru.app.spring.orderservice.domain.exception.customException.CanNotCancelOrderException;
import ru.app.spring.orderservice.domain.exception.customException.OrderedProductDeactivatedOnWarehouse;
import ru.app.spring.orderservice.domain.external.WarehouseHttpClient;
import ru.app.spring.orderservice.domain.mapper.OrderMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderRepository orderRepository;
    private final WarehouseHttpClient warehouseHttpClient;

    @Transactional
    public OrderResponseDto create(OrderRequestDto orderRequestDto, String idempotencyKey) {
        log.info("Create order with request: {}", orderRequestDto);

        var existingEntity = orderRepository.findByCustomerIdAndIdempotencyKey(
                orderRequestDto.customerId(),
                idempotencyKey
        );
        if (existingEntity.isPresent()) {
            log.info("Return existing order with id={} for idempotency key={}",
                    existingEntity.get().getId(), idempotencyKey);
            return orderMapper.toDto(existingEntity.get());
        }

        var entity = orderMapper.toEntity(orderRequestDto);
        entity.setIdempotencyKey(idempotencyKey);
        entity.setStatus(OrderStatus.CREATED);
        entity.setCreatedAt(LocalDateTime.now());

        validateOrderItemsAndCalculateTotal(entity);

        return orderMapper.toDto(orderRepository.save(entity));
    }


    public OrderResponseDto getById(Long id) {
        log.info("Get order with id: {}", id);
        var entity = getOrderEntityByIdOrThrowException(id);
        return orderMapper.toDto(entity);
    }

    @Transactional
    public OrderResponseDto cancelOrder(Long id) {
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

        var pageSize = filter.pageSize() != null
                ? filter.pageSize()
                : 10;
        var pageNumber = filter.pageNumber() != null
                ? filter.pageNumber()
                : 0;
        var customerId = filter.customerId();
        var status = filter.orderStatus();

        var pageable = Pageable.ofSize(pageSize).withPage(pageNumber);


        var pageResult = orderRepository.searchAllByFilter(
                customerId,
                status,
                pageable
        );

        List<OrderEntity> allEntities = pageResult.getContent();

        return allEntities.stream().map(orderMapper::toDto).toList();
    }



    public void validateOrderItemsAndCalculateTotal(OrderEntity orderEntity) {

        BigDecimal totalPrice = BigDecimal.ZERO;

        for (int i =0; i<orderEntity.getItems().size(); i++){
            var item = orderEntity.getItems().get(i);
            var response = warehouseHttpClient.addressingToWarehouse(item.getProductId());

            if(response.productStatus() != ProductStatus.ACTIVE){
                throw new OrderedProductDeactivatedOnWarehouse(
                        "Product is not active on warehouse, id= " + response.productId() );
            }

            item.setUnitPrice(response.unitPrice());

            totalPrice = totalPrice.add(
                    response.unitPrice()
                            .multiply(BigDecimal.valueOf(item.getQuantity())));

        }
        orderEntity.setTotalAmount(totalPrice);
    }

    public OrderEntity getOrderEntityByIdOrThrowException(Long id) {
        return orderRepository.findWithItems(id).orElseThrow(
                () -> new EntityNotFoundException("Order with id " + id + " not found")
        );
    }
}
