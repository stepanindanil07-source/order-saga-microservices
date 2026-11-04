package ru.app.spring.orderservice.api.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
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
import ru.app.spring.orderservice.domain.exception.customException.ToManyProductQuantityException;
import ru.app.spring.orderservice.domain.exception.customException.ToManyProductsForOrderException;
import ru.app.spring.orderservice.domain.service.OrderService;

import java.util.List;

@RestController
@RequestMapping("/orders")
@Slf4j
@RequiredArgsConstructor
@Validated
public class OrderController {

    private final OrderService orderService;

    @PostMapping()
    public ResponseEntity<OrderResponseDto> create(
            @RequestHeader("Idempotency-Key") @Size(min = 1, max = 100) String idempotencyKey,
            @Valid @RequestBody OrderRequestDto orderRequestDto){
        log.info("Create method in controller avoid with request={}", orderRequestDto);

        validCounts(orderRequestDto);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.create(orderRequestDto, idempotencyKey));
    }

    @GetMapping("{id}")
    public ResponseEntity<OrderResponseDto> get(
            @Positive @PathVariable("id") Long id
    ){
        log.info("Get method in controller avoid with id={}", id);

        return ResponseEntity.status(HttpStatus.OK)
                .body(orderService.getById(id));
    }

    @PatchMapping("{id}/cancel")
    public ResponseEntity<OrderResponseDto> cancel(
            @Positive @PathVariable("id") Long id
    ){
        log.info("Cancel method in controller avoid with id={}", id);

        return ResponseEntity.status(HttpStatus.OK)
                .body(orderService.cancelOrder(id));

    }

    @GetMapping()
    public ResponseEntity<List<OrderResponseDto>> getAllByFilter(
            @RequestParam(name = "customerId",required = false) Long customerId,
            @Positive @Max(25) @RequestParam(name = "pageSize",required = false) Integer pageSize,
            @PositiveOrZero @RequestParam(name = "pageNumber",required = false)  Integer pageNumber,
            @RequestParam(name = "status",required = false) OrderStatus status
    ){
        log.info("Get method in controller avoid with all orders");
        var filter = new OrderSearchFilter(
                customerId,
                pageSize,
                status,
                pageNumber
        );

        return ResponseEntity.status(HttpStatus.OK)
                .body(orderService.getAllByFilter(filter));
    }

    @PostMapping("/{id}/pay")
    public  ResponseEntity<OrderResponseDto> pay(
            @Positive @PathVariable("id") Long id,
            @RequestHeader("IdempotencyKey") String idempotencyKey
    ){
        log.info("Pay method in controller avoid with id={}", id);

        return ResponseEntity.status(HttpStatus.OK)
                .body(orderService.pay(id, idempotencyKey));
    }

    @PostMapping("/{id}/refund")
    public  ResponseEntity<OrderResponseDto> refund(
            @Positive @PathVariable("id") Long id
    ){
        log.info("Refund method in controller avoid with id={}", id);

        return ResponseEntity.status(HttpStatus.OK)
                .body(orderService.refundPay(id));
    }


    public boolean validCounts(OrderRequestDto orderRequestDto){
        int countsOfProductsIds = orderRequestDto.orderItemsMap().keySet().size();
        orderRequestDto.orderItemsMap().forEach(( key, value) -> {
            if(orderRequestDto.orderItemsMap().get(key) > 1000){
                throw new ToManyProductQuantityException("Can`t ordered more than 1000 quantity of product");
            }
        });

        if(countsOfProductsIds > 50){
            throw new ToManyProductsForOrderException("Can`t ordered more than 50 products");
        }

        return true;
    }
}
