package ru.app.spring.orderservice.domain.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import ru.app.spring.orderservice.api.dto.OrderRequestDto;
import ru.app.spring.orderservice.api.dto.OrderResponseDto;
import ru.app.spring.orderservice.api.dto.OrderSearchFilter;
import ru.app.spring.orderservice.domain.db.entity.OrderEntity;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.exception.customException.WarehouseReservationConflictException;
import ru.app.spring.orderservice.domain.external.enums.ProductStatus;
import ru.app.spring.orderservice.domain.exception.customException.CanNotCancelOrderException;
import ru.app.spring.orderservice.domain.exception.customException.OrderedProductDeactivatedOnWarehouse;
import ru.app.spring.orderservice.domain.external.dto.ReservationRequestDto;
import ru.app.spring.orderservice.domain.external.dto.СreateReservationForOrderItemsResponseDto;
import ru.app.spring.orderservice.domain.external.http.WarehouseHttpClient;
import ru.app.spring.orderservice.domain.mapper.OrderMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderRepository orderRepository;
    private final WarehouseHttpClient warehouseHttpClient;
    private final OrderTransactionalService orderTransactionalService;

    private final OrderService orderService;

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
        validateOrderItemsAndCalculateTotal(entity);

        entity.setStatus(OrderStatus.CREATED);
        entity.setIdempotencyKey(idempotencyKey);
        entity.setCreatedAt(LocalDateTime.now());


        var savedEntity = orderTransactionalService.createAndSaveOrder(entity);

        try{
            sendRequestToWarehouseForCreateReservation(savedEntity);
        } catch (WarehouseReservationConflictException e){
            orderTransactionalService.markRejected(savedEntity.getId());
            throw e;
        }

        return orderTransactionalService.markReserved(entity.getId());
    }



    public OrderResponseDto getById(Long id) {
        log.info("Get order with id: {}", id);
        var entity = getOrderEntityByIdOrThrowException(id);
        return orderMapper.toDto(entity);
    }


    public OrderResponseDto cancelOrder(Long id) {
        log.info("Cancel order with id: {}", id);
        var entity = getOrderEntityByIdOrThrowException(id);

        if(!entity.getStatus().equals(OrderStatus.CREATED)
                && !entity.getStatus().equals(OrderStatus.RESERVED)){
            throw new CanNotCancelOrderException("Can not cancel order with id= " + id +
                    " and status= " + entity.getStatus());
        }

        var canceledEntity = orderTransactionalService.cancelOrder(entity.getId());

        warehouseHttpClient.releaseReservationForOrder(canceledEntity.getId());

        return orderMapper.toDto(orderRepository.save(canceledEntity));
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
        log.info("Validate order items and calculate total for order with id={}", orderEntity.getId());

        BigDecimal totalPrice = BigDecimal.ZERO;

        for (int i =0; i<orderEntity.getItems().size(); i++){
            var item = orderEntity.getItems().get(i);
            var response = warehouseHttpClient.getStatusOfProducts(item.getProductId());

            if(!ProductStatus.ACTIVE.equals(response.productStatus())){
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


    private СreateReservationForOrderItemsResponseDto sendRequestToWarehouseForCreateReservation(OrderEntity entity) {
        log.info("Create reservation for order with id={}", entity.getId());

        Map<Long, Integer> items = new HashMap<>();

        for (var item : entity.getItems()) {
            items.put(item.getProductId(), item.getQuantity());
        }

        ReservationRequestDto requestDto = new ReservationRequestDto(
                entity.getId(),
                items
        );

        return warehouseHttpClient
                .createReservationForOrderItems(requestDto);
    }

}
