package ru.app.spring.deliveryservice.api.controller;

import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.app.spring.deliveryservice.api.dto.ShipmentResponseDto;
import ru.app.spring.deliveryservice.domain.db.entity.ShipmentEntity;
import ru.app.spring.deliveryservice.domain.service.ShipmentService;

@RestController
@RequestMapping("/shipments")
@RequiredArgsConstructor
@Validated
@Slf4j
public class ShipmentController {

    private final ShipmentService shipmentService;

    @GetMapping("/{id}")
    public ResponseEntity<ShipmentResponseDto> getById(@Positive @PathVariable("id") Long id) {
        return ResponseEntity.ok(toDto(shipmentService.getById(id)));
    }

    @GetMapping
    public ResponseEntity<ShipmentResponseDto> getByOrderId(@Positive @RequestParam("orderId") Long orderId) {
        return ResponseEntity.ok(toDto(shipmentService.getByOrderId(orderId)));
    }

    private ShipmentResponseDto toDto(ShipmentEntity shipment) {
        var history = shipmentService.getHistory(shipment.getId()).stream()
                .map(h -> new ShipmentResponseDto.StatusChangeDto(h.getFromStatus(), h.getToStatus(), h.getChangedAt()))
                .toList();

        return new ShipmentResponseDto(
                shipment.getId(),
                shipment.getOrderId(),
                shipment.getCustomerId(),
                shipment.getStatus(),
                shipment.getEta(),
                shipment.getCreatedAt(),
                shipment.getDispatchedAt(),
                shipment.getDeliveredAt(),
                history
        );
    }
}
