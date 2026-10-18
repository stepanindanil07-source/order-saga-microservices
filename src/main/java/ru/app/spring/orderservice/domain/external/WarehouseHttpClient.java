package ru.app.spring.orderservice.domain.external;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;
import ru.app.spring.orderservice.api.dto.OrderResponseDto;

@HttpExchange(
        accept = "application/json",
        contentType = "application/json",
        url = "/api/warehouse"
)
public interface WarehouseHttpClient {

    @PostExchange
    OrderResponseDto addressingToWarehouse(@Valid @RequestBody OrderResponseDto request);
}