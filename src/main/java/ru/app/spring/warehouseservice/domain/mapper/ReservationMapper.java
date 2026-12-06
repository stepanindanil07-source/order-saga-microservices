package ru.app.spring.warehouseservice.domain.mapper;

import org.springframework.stereotype.Component;
import ru.app.spring.warehouseservice.api.dto.reservationDto.ReservationItemDto;
import ru.app.spring.warehouseservice.api.dto.reservationDto.ReservationResponseDto;
import ru.app.spring.warehouseservice.domain.db.entity.ReservationEntity;
import ru.app.spring.warehouseservice.domain.db.entity.ReservedItemEntity;
import ru.app.spring.warehouseservice.domain.external.kafka.incomingDto.OrderItemDto;

import java.util.ArrayList;
import java.util.List;

@Component
public class ReservationMapper {

    public ReservationEntity toEntity(Long orderId, List<OrderItemDto> items) {

        var reservationEntity = ReservationEntity.builder()
                .orderId(orderId)
                .build();

        List<ReservedItemEntity> reservedItemEntities  = new ArrayList<>();

        for (var entry : items) {

            Long productId = entry.productId();
            Integer reserved = entry.quantity();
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

        List<ReservationItemDto> reservedItems = new ArrayList<>();

        for (var item : reservationEntity.getReservedItems()) {
            reservedItems.add(new ReservationItemDto(
                    item.getProductId(),
                    item.getReserved()
            ));
        }

        var reservationtDto = new ReservationResponseDto(
                reservationEntity.getId(),
                reservationEntity.getOrderId(),
                reservedItems,
                reservationEntity.getStatus()
        );

        return reservationtDto;
    }
}
