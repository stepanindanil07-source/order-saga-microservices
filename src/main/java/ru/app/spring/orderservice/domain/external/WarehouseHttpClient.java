package ru.app.spring.orderservice.domain.external;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import ru.app.spring.orderservice.api.dto.AvoidWarehouseResponseDto;

@HttpExchange(
        accept = "application/json",
        contentType = "application/json",
        url = "/warehouse/products"
)
public interface WarehouseHttpClient {

    @GetExchange("/{productId}")
    AvoidWarehouseResponseDto addressingToWarehouse(
            @PathVariable("productId") Long productId);
}