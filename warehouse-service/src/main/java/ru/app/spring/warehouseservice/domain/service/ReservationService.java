package ru.app.spring.warehouseservice.domain.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.warehouseservice.api.dto.reservationDto.ReservationResponseDto;
import ru.app.spring.warehouseservice.domain.db.entity.ReservedItemEntity;
import ru.app.spring.warehouseservice.domain.db.repository.ProductEntityRepository;
import ru.app.spring.warehouseservice.domain.db.repository.ReservationEntityRepository;
import ru.app.spring.warehouseservice.domain.db.repository.StockEntityRepository;
import ru.app.spring.warehouseservice.domain.enums.ProductStatus;
import ru.app.spring.warehouseservice.domain.enums.ReservationStatus;
import ru.app.spring.warehouseservice.domain.exceptionWork.customException.ReservationAlreadyReleasedException;
import ru.app.spring.warehouseservice.domain.exceptionWork.entity.InsufficientItem;
import ru.app.spring.warehouseservice.domain.external.kafka.eventProcessing.ReservationCreationOutcome;
import ru.app.spring.warehouseservice.domain.external.kafka.eventProcessing.ReservationCreationResult;
import ru.app.spring.warehouseservice.domain.external.kafka.eventProcessing.ReservationFailureReason;
import ru.app.spring.warehouseservice.domain.external.kafka.incomingDto.OrderItemDto;
import ru.app.spring.warehouseservice.domain.mapper.ReservationMapper;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationMapper reservationMapper;
    private final ReservationEntityRepository reservationEntityRepository;
    private final ProductEntityRepository productEntityRepository;
    private final StockEntityRepository stockEntityRepository;

    @Transactional(propagation = Propagation.REQUIRED)
    public ReservationCreationResult create(Long orderId, List<OrderItemDto> items) {
        log.info("Creating reservation for orderId={}", orderId);

        var existingEntity = reservationEntityRepository.findByOrderId(orderId);

        if (existingEntity.isPresent()) {
            log.info("Reservation already exists, id={}, orderId={}",
                    existingEntity.get().getId(), orderId);
            return new ReservationCreationResult(
                    ReservationCreationOutcome.ALREADY_EXISTS,
                    existingEntity.get().getId(),
                    null,
                    List.of()
            );
        }

        var reservationEntity = reservationMapper.toEntity(orderId, items);
        List<InsufficientItem> insufficientItems = new ArrayList<>();

        for (ReservedItemEntity item : reservationEntity.getReservedItems()) {

            var productOpt = productEntityRepository.findById(item.getProductId());

            if (productOpt.isEmpty()) {
                log.warn("Product not found id={}, orderId={}", item.getProductId(), orderId);
                reservationEntity.setStatus(ReservationStatus.REJECTED);
                var saved = reservationEntityRepository.save(reservationEntity);
                return new ReservationCreationResult(
                        ReservationCreationOutcome.REJECTED,
                        saved.getId(),
                        ReservationFailureReason.PRODUCT_NOT_FOUND,
                        List.of()
                );
            }

            var product = productOpt.get();

            if (!ProductStatus.ACTIVE.equals(product.getStatus())) {
                log.warn("Product id={} is not ACTIVE, orderId={}", item.getProductId(), orderId);
                reservationEntity.setStatus(ReservationStatus.REJECTED);
                var saved = reservationEntityRepository.save(reservationEntity);
                return new ReservationCreationResult(
                        ReservationCreationOutcome.REJECTED,
                        saved.getId(),
                        ReservationFailureReason.PRODUCT_NOT_ACTIVE,
                        List.of()
                );
            }

            int available = product.getQuantityStock().getAvailable();
            if (available < item.getReserved()) {
                insufficientItems.add(new InsufficientItem(
                        item.getProductId(),
                        item.getReserved(),
                        available
                ));
            }
        }

        if (!insufficientItems.isEmpty()) {
            reservationEntity.setStatus(ReservationStatus.REJECTED);
            var saved = reservationEntityRepository.save(reservationEntity);
            log.warn("Insufficient stock for orderId={}, items={}", orderId, insufficientItems);
            return new ReservationCreationResult(
                    ReservationCreationOutcome.REJECTED,
                    saved.getId(),
                    ReservationFailureReason.INSUFFICIENT_STOCK,
                    insufficientItems
            );
        }

        for (ReservedItemEntity item : reservationEntity.getReservedItems()) {
            stockEntityRepository.changeRemainsForReservation(item.getProductId(), item.getReserved());
        }

        reservationEntity.setStatus(ReservationStatus.ACTIVE);
        var saved = reservationEntityRepository.save(reservationEntity);

        log.info("Reservation created, id={}, orderId={}", saved.getId(), orderId);
        return new ReservationCreationResult(
                ReservationCreationOutcome.CREATED,
                saved.getId(),
                null,
                List.of()
        );
    }

    public ReservationResponseDto getById(Long orderId) {
        log.info("Getting reservation for orderId={}", orderId);
        var reservationEntity = reservationEntityRepository.findByOrderId(orderId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Reservation not found for orderId=" + orderId));
        return reservationMapper.toDto(reservationEntity);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public ReservationResponseDto release(Long orderId) {
        log.info("Releasing reservation for orderId={}", orderId);

        var reservationEntity = reservationEntityRepository.findByOrderId(orderId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Reservation not found for orderId=" + orderId));

        if (ReservationStatus.RELEASED.equals(reservationEntity.getStatus())) {
            throw new ReservationAlreadyReleasedException("Reservation is already released");
        }

        // REJECTED резерв не менял остатки — снимать нечего
        if (ReservationStatus.REJECTED.equals(reservationEntity.getStatus())) {
            log.info("Reservation was REJECTED, nothing to release for orderId={}", orderId);
            return reservationMapper.toDto(reservationEntity);
        }

        reservationEntityRepository.changeToReleased(reservationEntity.getId(), ReservationStatus.RELEASED);
        reservationEntity.setStatus(ReservationStatus.RELEASED);

        for (ReservedItemEntity item : reservationEntity.getReservedItems()) {
            stockEntityRepository.changeRemainsForReleased(item.getProductId(), item.getReserved());
        }

        return reservationMapper.toDto(reservationEntity);
    }
}
