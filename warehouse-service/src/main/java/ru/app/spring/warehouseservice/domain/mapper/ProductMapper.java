package ru.app.spring.warehouseservice.domain.mapper;

import org.springframework.stereotype.Component;
import ru.app.spring.warehouseservice.api.dto.productDto.ProductRequestDto;
import ru.app.spring.warehouseservice.api.dto.productDto.ProductResponseDto;
import ru.app.spring.warehouseservice.domain.db.entity.ProductEntity;

@Component
public class ProductMapper {

    public ProductEntity toEntity(ProductRequestDto requestProductDto) {
        var productEntity = ProductEntity.builder()
                .name(requestProductDto.name())
                .price(requestProductDto.price())
                .sku(requestProductDto.sku())
                .build();
        return productEntity;
    }

    public ProductResponseDto toDto(ProductEntity productEntity) {
        var responseProductDto = new ProductResponseDto(
                productEntity.getId(),
                productEntity.getName(),
                productEntity.getSku(),
                productEntity.getPrice(),
                productEntity.getStatus()
        );
        return responseProductDto;
    }
}
