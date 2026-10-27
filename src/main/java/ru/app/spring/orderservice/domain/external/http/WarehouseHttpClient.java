package ru.app.spring.orderservice.domain.external.http;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;
import ru.app.spring.orderservice.domain.external.dto.ProductResponseDto;
import ru.app.spring.orderservice.domain.external.dto.ReservationRequestDto;
import ru.app.spring.orderservice.domain.external.dto.ReservationResponseDto;

@HttpExchange(
        accept = "application/json",
        contentType = "application/json",
        url = "/warehouse"
)
public interface WarehouseHttpClient {

    @GetExchange("/products/{productId}")
    ProductResponseDto getStatusOfProducts(
            @PathVariable("productId") Long productId
    );

    @PostExchange("/reservations")
    ReservationResponseDto createReservationForOrderItems(
            @RequestBody ReservationRequestDto reservationRequestDto
    );

    @PostExchange("reservations/{orderId}/release")
    ReservationResponseDto releaseReservationForOrder(
            @PathVariable("orderId") Long orderId
    );

    @GetExchange("/reservations/{orderId}")
    ReservationResponseDto getReservationForOrder(
            @PathVariable("orderId") Long orderId
    );


}