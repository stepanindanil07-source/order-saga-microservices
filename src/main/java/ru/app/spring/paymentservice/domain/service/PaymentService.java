package ru.app.spring.paymentservice.domain.service;

import jakarta.persistence.EntityNotFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.paymentservice.api.dto.PaymentRequestDto;
import ru.app.spring.paymentservice.api.dto.PaymentResponseDto;
import ru.app.spring.paymentservice.api.dto.PaymentSearchFilter;
import ru.app.spring.paymentservice.domain.db.entity.PaymentEntity;
import ru.app.spring.paymentservice.domain.enums.CurrencyType;
import ru.app.spring.paymentservice.domain.enums.PaymentStatus;
import ru.app.spring.paymentservice.domain.exceptionWorking.customException.SameIdempotencyKeyButAnotherBodyException;
import ru.app.spring.paymentservice.domain.mapper.PaymentMapper;
import ru.app.spring.paymentservice.domain.db.repository.PaymentRepository;

import java.math.BigDecimal;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentMapper paymentMapper;

    @Transactional
    public PaymentResponseDto create(PaymentRequestDto request, String idempotencyKey) {
        log.info("Creating payment with request: {} ", request);
        var existingEntity = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existingEntity.isPresent()) {
            checkIsExistingEntityEqualsRequest(request,existingEntity.get());
            return paymentMapper.toDto(existingEntity.get());
        }

        var entity = paymentMapper.toEntity(request);
        entity.setIdempotencyKey(idempotencyKey);
        entity.setStatus(PaymentStatus.PENDING);

        return paymentMapper.toDto(paymentRepository.save(entity));
    }

    public List<PaymentResponseDto> searchAllByFilter(PaymentSearchFilter filter) {
        log.info("Searching all payments with filter: {}", filter);

        int pageSize = filter.pageSize() != null
                ? filter.pageSize()
                : 10;

        int pageNumber = filter.pageNumber() !=0
                ? filter.pageNumber()
                : 0;

        BigDecimal amount = filter.amount();
        CurrencyType currencyType = filter.currencyType();
        Long orderId = filter.orderId();

        var pageable = Pageable.ofSize(pageSize).withPage(pageNumber);

        var pageResult = paymentRepository.searchAllByFilter(
                amount,
                currencyType,
                orderId,
                pageable

        );

        List<PaymentEntity> allEntities = pageResult.getContent();

        return  allEntities.stream().map(paymentMapper::toDto).toList();
    }

    public PaymentResponseDto getByOrderId(Long orderId) {
        log.info("Getting payment by order id {}", orderId);
        var entity = paymentRepository.findByOrderId(orderId).orElseThrow(
                () -> new EntityNotFoundException("Payment not found with order id " + orderId));
        return paymentMapper.toDto(entity);
    }

    public PaymentResponseDto getByPaymentId(Long paymentId) {
        log.info("Getting payment by id {}", paymentId);
        var entity = findByIdOrThrowException(paymentId);
        return paymentMapper.toDto(entity);
    }

    @Transactional
    public PaymentResponseDto refund(Long paymentId) {
        log.info("Refunding payment by id {}", paymentId);
        return null;
    }

    public void checkIsExistingEntityEqualsRequest(PaymentRequestDto request, PaymentEntity entity) {
        String msg;
        if (!request.orderId().equals(entity.getOrderId()))   {
            msg = "Different order id between payment entity and request,payment id=" + entity.getId();
            log.info(msg);
            throw new SameIdempotencyKeyButAnotherBodyException(msg);
        }
        if (request.amount().compareTo(entity.getAmount()) !=0) {
            msg = "Different amount between payment entity and request,payment id=" + entity.getId();
            log.info(msg);
            throw new SameIdempotencyKeyButAnotherBodyException(msg);
        }
        if (!request.currencyType().equals(entity.getCurrencyType())) {
            msg = "Different currency type between payment entity and request,payment id=" + entity.getId();
            log.info(msg);
            throw new SameIdempotencyKeyButAnotherBodyException(msg);
        }
    }

    public PaymentEntity findByIdOrThrowException(Long id) {
        var entity = paymentRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Payment not found with id " + id)
        );
        return entity;
    }
}
