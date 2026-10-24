package ru.app.spring.warehouseservice.api.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.app.spring.warehouseservice.api.dto.productDto.ProductRequestDto;
import ru.app.spring.warehouseservice.api.dto.productDto.ProductResponseDto;
import ru.app.spring.warehouseservice.api.dto.productDto.ProductSearchFilter;
import ru.app.spring.warehouseservice.api.dto.reservationDto.ReservationRequestDto;
import ru.app.spring.warehouseservice.api.dto.reservationDto.ReservationResponseDto;
import ru.app.spring.warehouseservice.domain.enums.ProductStatus;
import ru.app.spring.warehouseservice.domain.service.ProductService;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/warehouse/products")
@Slf4j
@RequiredArgsConstructor
@Validated
public class ProductController {

    private final ProductService productService;

    @PostMapping()
    public ResponseEntity<ProductResponseDto> create(
            @RequestHeader("Idempotency-Key") @Size(min = 1,max = 100) String idempotencyKey,
            @Valid @RequestBody ProductRequestDto request
    ) {
        log.info("called create product endpoint with request {}", request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.createProduct(request,idempotencyKey));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponseDto> get(
            @Positive @PathVariable Long id
    ) {
        log.info("called get product endpoint with id {}", id);
        return ResponseEntity.status(HttpStatus.OK)
                .body(productService.getProductById(id));
    }

    @GetMapping()
    public ResponseEntity<List<ProductResponseDto>> getAllByFilter(
            @RequestParam(name = "name", required = false) String name,
            @RequestParam(name = "status", required = false) ProductStatus status,
            @Positive @RequestParam(name = "pageSize", required = false) Integer pageSize,
            @Positive @Max(25) @RequestParam(name = "pageNumber",required = false) Integer pageCount
    ) {
        log.info("called get all api method");
        var filter = new ProductSearchFilter(
                name,
                status,
                pageSize,
                pageCount
        );
        return ResponseEntity.status(HttpStatus.OK)
                .body(productService.getAllByFilter(filter));
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<ProductResponseDto> activate(
            @Positive @PathVariable Long id
    ){
        log.info("called activate product endpoint with id {}", id);
        return ResponseEntity.status(HttpStatus.OK)
                .body(productService.activateProduct(id));
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<ProductResponseDto> deactivate(
            @Positive @PathVariable Long id
    ){
        log.info("called deactivate product endpoint with id {}", id);
        return ResponseEntity.status(HttpStatus.OK)
                .body(productService.deactivateProduct(id));
    }

    @PatchMapping("/{id}/name")
    public ResponseEntity<ProductResponseDto> updateName(
            @Positive @PathVariable Long id,
            @RequestParam String name
    ){
        log.info("called update product endpoint with id {}", id);
        return ResponseEntity.status(HttpStatus.OK)
                .body(productService.updateName(id,name));
    }

    @PatchMapping("/{id}/price")
    public ResponseEntity<ProductResponseDto> updatePrice(
            @Positive @PathVariable Long id,
            @RequestParam
            @DecimalMin(value = "0",inclusive = false)
            @Digits(integer = 11, fraction = 2)
            BigDecimal price
    ){
        log.info("called update product endpoint with id {}", id);
        return ResponseEntity.status(HttpStatus.OK)
                .body(productService.updatePrice(id,price));
    }

}
