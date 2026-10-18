package ru.app.spring.orderservice.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import ru.app.spring.orderservice.domain.enums.OrderStatus;


import java.util.List;

public record OrderSearchFilter(
        @Positive Long customerId,
        @Positive Long productsId,
        @Positive Integer quantity,
        @Positive Integer pageSize,
        OrderStatus orderStatus,
        @Positive Integer pageNumber

) {
}
