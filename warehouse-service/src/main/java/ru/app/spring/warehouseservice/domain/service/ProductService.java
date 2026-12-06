package ru.app.spring.warehouseservice.domain.service;

import jakarta.persistence.EntityNotFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.warehouseservice.api.dto.productDto.ProductRequestDto;
import ru.app.spring.warehouseservice.api.dto.productDto.ProductResponseDto;
import ru.app.spring.warehouseservice.api.dto.productDto.ProductSearchFilter;
import ru.app.spring.warehouseservice.domain.db.repository.ProductEntityRepository;
import ru.app.spring.warehouseservice.domain.db.repository.StockEntityRepository;
import ru.app.spring.warehouseservice.domain.db.entity.StockEntity;
import ru.app.spring.warehouseservice.domain.exceptionWork.customException.DuplicateSkuException;
import ru.app.spring.warehouseservice.domain.db.entity.ProductEntity;
import ru.app.spring.warehouseservice.domain.enums.ProductStatus;
import ru.app.spring.warehouseservice.domain.exceptionWork.customException.ValueAlreadySetException;
import ru.app.spring.warehouseservice.domain.mapper.ProductMapper;

import java.math.BigDecimal;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ProductService {

    private final ProductEntityRepository productEntityRepository;
    private final ProductMapper productMapper;
    private final StockEntityRepository stockEntityRepository;

    @Transactional
    public ProductResponseDto createProduct(ProductRequestDto request, String idempotencyKey) {
        log.info("Creating product in service, request: {}", request);

        var existingEntity = productEntityRepository.findByIdempotencyKey(idempotencyKey);
        if (existingEntity.isPresent()) {
            return productMapper.toDto(existingEntity.get());
        }

        var entity = productMapper.toEntity(request);
        entity.setSku(request.sku().toUpperCase());
        entity.setStatus(ProductStatus.DEACTIVATED);

        if (productEntityRepository.findBySku(entity.getSku())!=null) {
            throw new DuplicateSkuException("Duplication of SKU with another product, SKU = " + entity.getSku());
        }

        entity.setIdempotencyKey(idempotencyKey);
        var savedEntity = productEntityRepository.save(entity);

        StockEntity stockEntity = new StockEntity();
        stockEntity.setProduct(savedEntity);
        stockEntity.setQuantity(0);
        stockEntity.setReserved(0);
        stockEntity.setAvailable(0);

        stockEntityRepository.save(stockEntity);

        return productMapper.toDto(savedEntity);
    }

    public ProductResponseDto getProductById(Long id) {
        log.info("Getting product in service, id: {}", id);
        var entity = getEntityFromDb(id);

        return productMapper.toDto(entity);
    }

    public List<ProductResponseDto> getAllByFilter(ProductSearchFilter filter) {
        log.info("Getting all products in service");

        int pageSize = filter.pageSize() != null
                ? filter.pageSize()
                : 10;
        int pageNumber = filter.pageNumber() !=null
                ? filter.pageNumber()
                : 0;
        ProductStatus status = filter.status() !=null
                ? filter.status()
                : ProductStatus.ACTIVE;

        Pageable pageable = Pageable.ofSize(pageSize).withPage(pageNumber);

        var pageResult = productEntityRepository.searchAllByFilter(
                filter.name(),
                status,
                pageable);

        List<ProductEntity> allEntities = pageResult.getContent();

        return allEntities.stream().map(productMapper::toDto).toList();
    }

    @Transactional
    public ProductResponseDto activateProduct(Long id) {
        log.info("Activating product in service, id: {}", id);
        var entity = getEntityFromDb(id);
        if (entity.getStatus().equals(ProductStatus.ACTIVE)) {
            throw new ValueAlreadySetException("Product is already active.");
        }
        entity.setStatus(ProductStatus.ACTIVE);
        return productMapper.toDto(productEntityRepository.save(entity));
    }

    @Transactional
    public ProductResponseDto deactivateProduct(Long id) {
        log.info("Deactivating product in service, id: {}", id);
        var entity = getEntityFromDb(id);
        if (entity.getStatus().equals(ProductStatus.DEACTIVATED)) {
            throw new ValueAlreadySetException("Product is already deactivated.");
        }
        entity.setStatus(ProductStatus.DEACTIVATED);
        return productMapper.toDto(productEntityRepository.save(entity));
    }

    @Transactional
    public ProductResponseDto updateName(Long id, String name) {
        log.info("Updating product`s name in service, id: {}", id);
        var entity = getEntityFromDb(id);
        if(entity.getName().equals(name)){
            throw new ValueAlreadySetException("Product name is already in use.");
        }
        entity.setName(name);
        return productMapper.toDto(productEntityRepository.save(entity));
    }

    @Transactional
    public ProductResponseDto updatePrice(Long id, BigDecimal price) {
        log.info("Updating product`s price in service, id: {}", id);
        var entity = getEntityFromDb(id);
        if (entity.getPrice().compareTo(price)==0){
            throw new ValueAlreadySetException("Product price is already in use.");
        }
        entity.setPrice(price);
        return productMapper.toDto(productEntityRepository.save(entity));
    }

    private ProductEntity getEntityFromDb(Long id) {
        log.info("Getting product entity from db, id: {}", id);
        var entity = productEntityRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Product not found with id: " + id));
        return entity;
    }

}
