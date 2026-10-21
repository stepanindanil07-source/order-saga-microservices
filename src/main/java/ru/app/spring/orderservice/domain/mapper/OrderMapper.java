package ru.app.spring.orderservice.domain.mapper;

import org.springframework.stereotype.Component;
import ru.app.spring.orderservice.api.dto.OrderRequestDto;
import ru.app.spring.orderservice.api.dto.OrderResponseDto;
import ru.app.spring.orderservice.domain.db.entity.OrderEntity;
import ru.app.spring.orderservice.domain.db.entity.OrderItemEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class OrderMapper {

    public OrderEntity toEntity(OrderRequestDto orderRequestDto){

        var orderEntity = OrderEntity.builder()
                .customerId(orderRequestDto.customerId())
                .build();

        List<OrderItemEntity> orderItemEntities = new ArrayList<>();

        for (var entry : orderRequestDto.orderItemsMap().entrySet()) {

            Long productId = entry.getKey();
            Integer quantity = entry.getValue();
            var item = OrderItemEntity.builder()
                    .productId(productId)
                    .quantity(quantity)
                    .build();
            item.setOrderEntity(orderEntity);
            orderItemEntities.add(item);
        }

        orderEntity.setItems(orderItemEntities);
        return orderEntity;
    }

    public OrderResponseDto toDto(OrderEntity orderEntity){

        Map<Long,Integer> orderItemsMap = new HashMap<>();

        for (var item : orderEntity.getItems()) {
            orderItemsMap.put(
                    item.getProductId(),
                    item.getQuantity());
        }

        var orderDto = new OrderResponseDto(
                orderEntity.getId(),
                orderEntity.getCustomerId(),
                new HashMap<>(orderItemsMap),
                orderEntity.getTotalAmount(),
                orderEntity.getStatus(),
                orderEntity.getCreatedAt()
        );

        return orderDto;

    }

}
