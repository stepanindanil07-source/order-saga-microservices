package ru.app.spring.warehouseservice.api.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.app.spring.warehouseservice.api.dto.reservationDto.ReservationRequestDto;
import ru.app.spring.warehouseservice.api.dto.reservationDto.ReservationResponseDto;
import ru.app.spring.warehouseservice.domain.service.ProductService;
import ru.app.spring.warehouseservice.domain.service.ReservationService;

@RestController
@RequestMapping("warehouse/reservations")
@RequiredArgsConstructor
@Validated
@Slf4j
public class ReservationController {

    private final ReservationService reservationService;


/*    @PostMapping()
    public ResponseEntity<ReservationResponseDto> create(
            @RequestHeader("Idempotency-Key") @Size(min = 1, max = 100) String idempotencyKey,
            @Valid @RequestBody ReservationRequestDto request
    ){
        log.info("called reservation create endpoint with request {}", request);

        return ResponseEntity.status(HttpStatus.OK)
                .body(reservationService.create(request,idempotencyKey));
    }*/

    @GetMapping("/{orderId}")
    public ResponseEntity<ReservationResponseDto> getById(
            @Positive @PathVariable("orderId") Long orderId
    ){
        log.info("called reservation getById endpoint with id {}", orderId);

        return ResponseEntity.status(HttpStatus.OK)
                .body(reservationService.getById(orderId));
    }

    @PostMapping("/{orderId}/release")
    public ResponseEntity<ReservationResponseDto> release(
            @Positive @PathVariable("orderId") Long orderId
    ){
        log.info("called reservation release endpoint with id {}", orderId);

        return ResponseEntity.status(HttpStatus.OK)
                .body(reservationService.release(orderId));
    }
}
