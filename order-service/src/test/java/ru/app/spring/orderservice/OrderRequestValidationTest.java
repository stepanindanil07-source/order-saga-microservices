package ru.app.spring.orderservice;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import ru.app.spring.orderservice.api.dto.OrderItemDto;
import ru.app.spring.orderservice.api.dto.OrderRequestDto;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OrderRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void validOrder_hasNoViolations() {
        var request = new OrderRequestDto(1L, List.of(new OrderItemDto(1L, 2), new OrderItemDto(2L, 1)));

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void sameProductTwice_isRejected() {
        var request = new OrderRequestDto(1L, List.of(new OrderItemDto(1L, 2), new OrderItemDto(1L, 3)));

        assertThat(validator.validate(request))
                .extracting(v -> v.getMessage())
                .contains("Duplicate product in order: each product can appear only once");
    }

    @Test
    void emptyItemsAndZeroQuantity_areRejected() {
        assertThat(validator.validate(new OrderRequestDto(1L, List.of()))).isNotEmpty();
        assertThat(validator.validate(new OrderRequestDto(1L, List.of(new OrderItemDto(1L, 0))))).isNotEmpty();
    }
}
