package ru.app.spring.orderservice.domain.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.app.spring.orderservice.domain.external.dto.WarehouseDto.ProductResponseDto;
import ru.app.spring.orderservice.domain.external.dto.WarehouseDto.ReservationRequestDto;
import ru.app.spring.orderservice.domain.external.dto.WarehouseDto.ReservationResponseDto;
import ru.app.spring.orderservice.domain.external.http.WarehouseService.WarehouseHttpClient;

@Service
@Slf4j
@RequiredArgsConstructor
public class WarehouseGatewayService {

    private final WarehouseHttpClient warehouseHttpClient;

    @Retry(name = "warehouse")
    @CircuitBreaker(name = "warehouse")
    public ReservationResponseDto createReservationForOrderItems(
            ReservationRequestDto request
    ) {
        return warehouseHttpClient.createReservationForOrderItems(request);
    }

    @Retry(name = "warehouse")
    @CircuitBreaker(name = "warehouse")
    public ProductResponseDto getStatusOfProducts(
            Long productId
    ) {
        return warehouseHttpClient.getStatusOfProducts(productId);
    }

    @Retry(name = "warehouse")
    @CircuitBreaker(name = "warehouse")
    public ReservationResponseDto releaseReservationForOrder(
            Long orderId
    ) {
        return warehouseHttpClient.releaseReservationForOrder(orderId);
    }

    @Retry(name = "warehouse")
    @CircuitBreaker(name = "warehouse")
    public ReservationResponseDto getReservationForOrder(
            Long orderId
    ) {
       return warehouseHttpClient.getReservationForOrder(orderId);
    }



}
