package ru.app.spring.orderservice.domain.service;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import ru.app.spring.orderservice.api.dto.OrderRequestDto;
import ru.app.spring.orderservice.api.dto.OrderResponseDto;
import ru.app.spring.orderservice.api.dto.OrderSearchFilter;
import ru.app.spring.orderservice.domain.db.entity.OrderEntity;
import ru.app.spring.orderservice.domain.db.repository.OrderRepository;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.exception.customException.*;
import ru.app.spring.orderservice.domain.external.dto.PaymentServiceDro.CurrencyType;
import ru.app.spring.orderservice.domain.external.dto.PaymentServiceDro.PaymentRequestDto;
import ru.app.spring.orderservice.domain.external.dto.PaymentServiceDro.PaymentStatus;
import ru.app.spring.orderservice.domain.external.dto.WarehouseDto.ProductResponseDto;
import ru.app.spring.orderservice.domain.external.dto.WarehouseDto.ReservationResponseDto;
import ru.app.spring.orderservice.domain.external.enums.ProductStatus;
import ru.app.spring.orderservice.domain.external.dto.WarehouseDto.ReservationRequestDto;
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
    private final OrderTransactionalService orderTransactionalService;
    private final WarehouseGatewayService warehouseGatewayService;
    private final PaymentGatewayService paymentGatewayService;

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

        if (!orderTransactionalService.startReservation(savedEntity.getId())) {
            throw new CanNotCancelOrderException(
                    "Order state changed before reservation could start, id="
                            + savedEntity.getId()
            );
        }

        try {
            sendRequestToWarehouseForCreateReservation(savedEntity);

            if (!orderTransactionalService.markReserved(savedEntity.getId())) {
                throw new IllegalStateException(
                        "Could not change order status to RESERVED, id="
                                + savedEntity.getId()
                );
            }

        } catch (WarehouseReservationConflictException e) {
            orderTransactionalService.markRejected(savedEntity.getId());
            throw e;
        }

        return orderMapper.toDto(getOrderEntityByIdOrThrowException(savedEntity.getId()));
    }



    public OrderResponseDto getById(Long id) {
        log.info("Get order with id: {}", id);
        var entity = getOrderEntityByIdOrThrowException(id);
        return orderMapper.toDto(entity);
    }


    public OrderResponseDto cancelOrder(Long id) {
        log.info("Cancel order with id={}", id);

        if (orderTransactionalService.cancelIfCreated(id)) {
            return orderMapper.toDto(getOrderEntityByIdOrThrowException(id));
        }

        if (orderTransactionalService.cancelIfReserved(id)) {
                tryReleaseReservation(id);
                return getById(id);
        }

        var entity = getOrderEntityByIdOrThrowException(id);

        if (entity.getStatus() == OrderStatus.CANCELLED) {
            if (entity.isReservationReleasePending()) {
                tryReleaseReservation(id);
            }

            return getById(id);
        }

        if (entity.getStatus() == OrderStatus.RESERVING) {
            throw new CanNotCancelOrderException("Reservation is in progress for order id=" + id);
        }

        throw new CanNotCancelOrderException("Cannot cancel order with id=" + id
                        + " and status=" + entity.getStatus()
        );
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

    public OrderResponseDto pay(Long id, String idempotencyKey) {
        log.info("Pay order with id={}", id);

        var entity = getOrderEntityByIdOrThrowException(id);

        boolean markedPending = orderTransactionalService.markPaymentPending(id);

        if (!markedPending) {

            entity = getOrderEntityByIdOrThrowException(id);

            if (entity.getStatus() == OrderStatus.PAID) {
                return orderMapper.toDto(entity);
            }

            if (entity.getStatus() != OrderStatus.PAYMENT_PENDING) {
                throw new CanNotPayOrderException("Can not pay order with this status,id=" + id
                        + " status=" + entity.getStatus());
            }

        }

        var requestForPayDto = new PaymentRequestDto(
                id,
                BigDecimal.TEN, /// ПЕРЕДЕЛАТЬ
                CurrencyType.RUB /// ПЕРЕДЕЛАТЬ
        );

        var response = paymentGatewayService.payOrder(idempotencyKey,requestForPayDto);

        if (response.status() == PaymentStatus.SUCCEEDED){
            boolean markedPaid = orderTransactionalService.markPaid(id);

            if (!markedPaid) {
                entity = getOrderEntityByIdOrThrowException(id);

                if (entity.getStatus() != OrderStatus.PAID) {
                    throw new CanNotPayOrderException("Could not mark order as PAID, id=" + id);
                }
            }

        } else if (response.status() == PaymentStatus.FAILED){
            boolean restored = orderTransactionalService.returnToReservedAfterPaymentFailure(id);

            if (!restored) {
                entity = getOrderEntityByIdOrThrowException(id);

                if (entity.getStatus() != OrderStatus.RESERVED) {
                    throw new CanNotPayOrderException("Could not restore order after failed payment, id=" + id);
                }
            }

            throw new PaymentWasFailedException("Payment failed for order with id=" + id);

        } else if (response.status() == PaymentStatus.PENDING) {

            log.info("Payment is still pending for order id={}", id);

        } else {
            throw new IllegalStateException("Unexpected payment status: " + response.status());
        }

        var actualEntity = getOrderEntityByIdOrThrowException(id);

        return orderMapper.toDto(actualEntity);
    }


    public OrderEntity getOrderEntityByIdOrThrowException(Long id) {
        return orderRepository.findWithItems(id).orElseThrow(
                () -> new EntityNotFoundException("Order with id " + id + " not found")
        );
    }

    public ReservationResponseDto sendRequestToWarehouseForCreateReservation(OrderEntity entity) {
        log.info("Send request to warehouse for create reservation with order id={}", entity.getId());

        Map<Long, Integer> items = new HashMap<>();

        for (var item : entity.getItems()) {
            items.put(item.getProductId(), item.getQuantity());
        }

        ReservationRequestDto requestDto = new ReservationRequestDto(
                entity.getId(),
                items
        );

        return warehouseGatewayService
                .createReservationForOrderItems(requestDto);
    }

    public void validateOrderItemsAndCalculateTotal(OrderEntity orderEntity) {
        log.info("Send request to warehouse for validate order items and calculate total for order with id={}", orderEntity.getId());

        BigDecimal totalPrice = BigDecimal.ZERO;

        for (int i =0; i<orderEntity.getItems().size(); i++){
            var item = orderEntity.getItems().get(i);
            ProductResponseDto response = warehouseGatewayService.getStatusOfProducts(item.getProductId());

            if(!ProductStatus.ACTIVE.equals(response.status())){
                throw new OrderedProductDeactivatedOnWarehouse(
                        "Product is not active on warehouse, id= " + response.productId() );
            }

            //item.setUnitPrice(response.unitPrice());

           // totalPrice = totalPrice.add(response.unitPrice()
           //                 .multiply(BigDecimal.valueOf(item.getQuantity())));

        }
        orderEntity.setTotalAmount(totalPrice);
    }

    public void tryReleaseReservation(Long orderId) {
        try {
            warehouseGatewayService.releaseReservationForOrder(orderId);

            boolean released =
                    orderTransactionalService.markReleased(orderId);

            if (!released) {
                log.warn("Warehouse reservation released, but pending flag was not updated for orderId={}", orderId);
            }

        } catch (ResourceAccessException
                 | HttpServerErrorException
                 | CallNotPermittedException e) {

            log.warn("Order {} is CANCELLED, but reservation release is pending", orderId, e);
        }
    }



}
