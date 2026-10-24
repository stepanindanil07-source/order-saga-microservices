package ru.app.spring.warehouseservice.domain.mapper;

import org.springframework.stereotype.Component;
import ru.app.spring.warehouseservice.api.dto.reservationDto.ReservationRequestDto;
import ru.app.spring.warehouseservice.api.dto.reservationDto.ReservationResponseDto;
import ru.app.spring.warehouseservice.domain.db.entity.ReservationEntity;
import ru.app.spring.warehouseservice.domain.db.entity.ReservedItemEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ReservationMapper {

    public ReservationEntity toEntity(ReservationRequestDto request) {

        var reservationEntity = ReservationEntity.builder()
                .orderId(request.orderId())
                .build();

        List<ReservedItemEntity> reservedItemEntities  = new ArrayList<>();

        for (var entry : request.itemsForReservations().entrySet()) {

            Long productId = entry.getKey();
            Integer reserved = entry.getValue();
            var item = ReservedItemEntity.builder()
                    .productId(productId)
                    .reserved(reserved)
                    .build();
            item.setReservationEntity(reservationEntity);
            reservedItemEntities.add(item);
        }

        reservationEntity.setReservedItems(reservedItemEntities);
        return reservationEntity;
    }

    public ReservationResponseDto toDto(ReservationEntity reservationEntity) {

        Map<Long,Integer> reservedItems = new HashMap<>();

        for (var item : reservationEntity.getReservedItems()) {
            reservedItems.put(
                    item.getProductId(),
                    item.getReserved());
        }

        var reservationtDto = new ReservationResponseDto(
                reservationEntity.getId(),
                reservationEntity.getOrderId(),
                new HashMap<>(reservedItems),
                reservationEntity.getStatus()
        );

        return reservationtDto;
    }
}
