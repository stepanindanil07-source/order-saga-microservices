package ru.app.spring.orderservice.domain.mapper;

import org.springframework.stereotype.Component;
import ru.app.spring.orderservice.api.dto.OrderRequestDto;
import ru.app.spring.orderservice.api.dto.OrderResponseDto;
import ru.app.spring.orderservice.domain.db.entity.OrderEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class OrderMapper {

    public OrderEntity toEntity(OrderRequestDto orderRequestDto){
        List<Integer> quantityList = new ArrayList<>();
        List<Long> productsIdList = new ArrayList<>();

        for (var entry : orderRequestDto.orderItemsMap().entrySet()) {
            productsIdList.add(entry.getKey());
            quantityList.add(entry.getValue());
        }


        var orderEntity = OrderEntity.builder()
                .customerId(orderRequestDto.customerId())
                .productList(productsIdList)
                .quantityList(quantityList)
                .build();

        return orderEntity;
    }

    public OrderResponseDto toDto(OrderEntity orderEntity){

        List<Integer> quantityList = orderEntity.getQuantityList();
        List<Long> productsIdList = orderEntity.getProductList();
        HashMap<Long,Integer> orderItemsMap = new HashMap<>();

        for (int i =0; i < quantityList.size(); i++){
            orderItemsMap.put(productsIdList.get(i),quantityList.get(i));
        }

        var orderDto = new OrderResponseDto(
                orderEntity.getCustomerId(),
                orderItemsMap,
                orderEntity.getTotalAmount(),
                orderEntity.getStatus()
        );

        return orderDto;

    }

}
