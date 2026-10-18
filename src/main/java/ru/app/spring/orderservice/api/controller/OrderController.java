package ru.app.spring.orderservice.api.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.app.spring.orderservice.api.dto.OrderRequestDto;
import ru.app.spring.orderservice.api.dto.OrderResponseDto;
import ru.app.spring.orderservice.domain.exception.customException.ToMuchProductQuantityException;
import ru.app.spring.orderservice.domain.exception.customException.ToMuchProductsForOrderException;
import ru.app.spring.orderservice.domain.service.OrderService;

@RestController
@RequestMapping("/orders")
@Slf4j
@RequiredArgsConstructor
@Validated
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/create")
    public ResponseEntity<OrderResponseDto> create(
            @Valid @RequestBody OrderRequestDto orderRequestDto){
        log.info("Create method in controller avoid with request={}", orderRequestDto);

        validCounts(orderRequestDto);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.create(orderRequestDto));
    }

    @GetMapping("get/{id}")
    public ResponseEntity<OrderResponseDto> get(
            @Positive @PathVariable("id") Long id
    ){
        log.info("Get method in controller avoid with id={}", id);

        return ResponseEntity.status(HttpStatus.OK)
                .body(orderService.getById(id));
    }

    @PatchMapping("cancel/{id}")
    public ResponseEntity<OrderResponseDto> cancel(
            @Positive @PathVariable("id") Long id
    ){
        log.info("Cancel method in controller avoid with id={}", id);

        return ResponseEntity.status(HttpStatus.OK)
                .body(orderService.cancelOrder(id));

    }


    public boolean validCounts(OrderRequestDto orderRequestDto){
        int countsOfProductsIds = orderRequestDto.orderItemsMap().keySet().size();
        orderRequestDto.orderItemsMap().forEach(( key, value) -> {
            if(orderRequestDto.orderItemsMap().get(key) > 1000){
                throw new ToMuchProductQuantityException("Can`t ordered more than 1000 quantity of product");
            }
        });

        if(countsOfProductsIds > 50){
            throw new ToMuchProductsForOrderException("Can`t ordered more than 50 products");
        }

        return true;
    }
}
