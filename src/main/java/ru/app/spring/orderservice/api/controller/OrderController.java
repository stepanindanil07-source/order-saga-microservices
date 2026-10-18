package ru.app.spring.orderservice.api.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.app.spring.orderservice.api.dto.OrderRequestDto;
import ru.app.spring.orderservice.api.dto.OrderResponseDto;
import ru.app.spring.orderservice.api.dto.OrderSearchFilter;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.exception.customException.ToMuchProductQuantityException;
import ru.app.spring.orderservice.domain.exception.customException.ToMuchProductsForOrderException;
import ru.app.spring.orderservice.domain.service.OrderService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    @GetMapping("/get")
    public ResponseEntity<List<OrderResponseDto>> getAllByFilter(
            @RequestParam(name = "customerId",required = false) Long customerId,
            @RequestParam(name = "productId",required = false) Long productId,
            @RequestParam(name = "productQuantitie",required = false) Integer quantity,
            @Positive @RequestParam(name = "PageSize",required = false) Integer pageSize,
            @Positive @Max(25) @RequestParam(name = "PageNumber",required = false)  Integer pageNumber,
            @RequestParam(name = "status",required = false) OrderStatus status
    ){
        log.info("Get method in controller avoid with all orders");
        var filter = new OrderSearchFilter(
                customerId,
                productId,
                quantity,
                pageSize,
                status,
                pageNumber
        );

        return ResponseEntity.status(HttpStatus.OK)
                .body(orderService.getAllByFilter(filter));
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
