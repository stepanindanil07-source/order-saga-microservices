package ru.app.spring.orderservice.domain.external.http;

import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;
import ru.app.spring.orderservice.domain.external.dto.GetItemsFromWarehouseToCheckStatusResponseDto;
import ru.app.spring.orderservice.domain.external.dto.ReservationRequestDto;
import ru.app.spring.orderservice.domain.external.dto.СreateReservationForOrderItemsResponseDto;

@HttpExchange(
        accept = "application/json",
        contentType = "application/json",
        url = "/warehouse"
)
public interface WarehouseHttpClient {

    @GetExchange("/products/{productId}")
    GetItemsFromWarehouseToCheckStatusResponseDto getStatusOfProducts(
            @PathVariable("productId") Long productId
    );

    @PostExchange("/reservations")
    СreateReservationForOrderItemsResponseDto createReservationForOrderItems(
            @RequestBody ReservationRequestDto reservationRequestDto
    );

    @PostExchange("/{orderId}/release")
    void releaseReservationForOrder(
            @PathVariable("orderId") Long orderId
    );


}