package ru.app.spring.paymentservice.domain.mapper;

import org.springframework.stereotype.Component;
import ru.app.spring.paymentservice.api.dto.PaymentRequestDto;
import ru.app.spring.paymentservice.api.dto.PaymentResponseDto;
import ru.app.spring.paymentservice.domain.db.entity.PaymentEntity;

@Component
public class PaymentMapper {

    public PaymentResponseDto toDto (PaymentEntity paymentEntity) {

        var response = new PaymentResponseDto(
                paymentEntity.getId(),
                paymentEntity.getOrderId(),
                paymentEntity.getAmount(),
                paymentEntity.getCurrencyType(),
                paymentEntity.getStatus()
        );

        return response;
    }

    public PaymentEntity toEntity(PaymentRequestDto paymentRequestDto) {

        var entity = PaymentEntity.builder()
                .orderId(paymentRequestDto.orderId())
                .amount(paymentRequestDto.amount())
                .currencyType(paymentRequestDto.currencyType())
                .build();

        return entity;
    }
}
