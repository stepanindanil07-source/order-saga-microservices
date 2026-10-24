package ru.app.spring.warehouseservice.domain.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestMapping;
import ru.app.spring.warehouseservice.api.dto.reservationDto.InsufficientItem;
import ru.app.spring.warehouseservice.api.dto.reservationDto.ReservationRequestDto;
import ru.app.spring.warehouseservice.api.dto.reservationDto.ReservationResponseDto;
import ru.app.spring.warehouseservice.domain.db.entity.ReservedItemEntity;
import ru.app.spring.warehouseservice.domain.db.repository.ProductEntityRepository;
import ru.app.spring.warehouseservice.domain.db.repository.ReservationEntityRepository;
import ru.app.spring.warehouseservice.domain.db.repository.StockEntityRepository;
import ru.app.spring.warehouseservice.domain.enums.ProductStatus;
import ru.app.spring.warehouseservice.domain.enums.ReservationStatus;
import ru.app.spring.warehouseservice.domain.exceptionWork.customException.CanNotCreateReservationsForNotActiveProduct;
import ru.app.spring.warehouseservice.domain.exceptionWork.customException.InsufficientStockException;
import ru.app.spring.warehouseservice.domain.exceptionWork.customException.ReservationAlreadyReleasedException;
import ru.app.spring.warehouseservice.domain.mapper.ReservationMapper;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
@RequestMapping("/warehouse/reservations")
public class ReservationService {

    private final ReservationMapper reservationMapper;
    private final ReservationEntityRepository reservationEntityRepository;
    private final ProductEntityRepository productEntityRepository;
    private final StockEntityRepository stockEntityRepository;

    @Transactional()
    public ReservationResponseDto create(ReservationRequestDto request, String idempotencyKey) {
        log.info("Creating reservation in service with request: {}", request);

        var existingEntity = reservationEntityRepository.findByOrderIdAndIdempotencyKey(
                request.orderId(),
                idempotencyKey);
        if (existingEntity.isPresent()) {
            log.info("Return existing order with id={} for idempotency key={}",
                    existingEntity.get().getId(), idempotencyKey);
            return reservationMapper.toDto(existingEntity.get());
        }

        var reservationEntity = reservationMapper.toEntity(request);
        List<InsufficientItem> insufficientItems = new ArrayList<>();
        int conflictAmount = 0;

        for (var item : reservationEntity.getReservedItems()){
            checkProductStatusAndPresence(item.getProductId());
            var conflictItem = checkProductAvailableStock(item,conflictAmount);
            if(conflictItem != null){
                insufficientItems.add(conflictItem);
            };
        }

        if(!insufficientItems.isEmpty()){
            throw new InsufficientStockException("Insufficient stock for reservations for some products",  insufficientItems );
        }

        for (var item : reservationEntity.getReservedItems()){
            stockEntityRepository.changeRemainsForReservation(item.getProductId(), item.getReserved());
        }

        reservationEntity.setStatus(ReservationStatus.ACTIVE);
        reservationEntity.setIdempotencyKey(idempotencyKey);
        return reservationMapper.toDto(reservationEntityRepository.save(reservationEntity));

    }

    public ReservationResponseDto getById(Long orderId) {
        log.info("Getting reservation for orderId={}", orderId);
        var reservationEntity = reservationEntityRepository.findById(orderId).orElseThrow(
                () -> new EntityNotFoundException("Reservation not found for orderId=" + orderId));

        return reservationMapper.toDto(reservationEntity);
    }


    @Transactional()
    public ReservationResponseDto release(Long orderId) {
        log.info("Releasing reservation for orderId={}", orderId);
        var reservationEntity = reservationEntityRepository.findById(orderId).orElseThrow(
                () -> new EntityNotFoundException("Reservation not found for orderId=" + orderId));

        if (ReservationStatus.RELEASED.equals(reservationEntity.getStatus())) {
            throw new ReservationAlreadyReleasedException("Reservation is already released");
        }

        reservationEntityRepository.changeToReleased(reservationEntity.getId(),ReservationStatus.RELEASED);

        for (var item : reservationEntity.getReservedItems()){
            stockEntityRepository.changeRemainsForReleased(item.getProductId(), item.getReserved());
        }

        return reservationMapper.toDto(reservationEntityRepository.save(reservationEntity));
    }




    private void checkProductStatusAndPresence(Long productId) {
        var entity = productEntityRepository.findById(productId)
                .orElseThrow(() -> new EntityNotFoundException("Product not found with id: " + productId));

        if (!ProductStatus.ACTIVE.equals(entity.getStatus())) {
            throw new CanNotCreateReservationsForNotActiveProduct("Can not create reservation for not active product, id: " + productId);
        }
    }

    private InsufficientItem checkProductAvailableStock(ReservedItemEntity item, int conflictAmount) {
        var entity = productEntityRepository.findById(item.getProductId());

        if(entity.get().getQuantityStock().getAvailable() < item.getReserved()){
            var insufficientItem = new InsufficientItem(
                    item.getProductId(),
                    item.getReserved(),
                    entity.get().getQuantityStock().getAvailable()
            );
            return insufficientItem;
        }
        return null;

    }


}
