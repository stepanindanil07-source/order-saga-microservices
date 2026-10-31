package ru.app.spring.paymentservice.domain.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.app.spring.paymentservice.domain.db.entity.PaymentStatusHistoryEntity;
import ru.app.spring.paymentservice.domain.db.repository.PaymentStatusHistoryRepository;
import ru.app.spring.paymentservice.domain.enums.PaymentStatus;
import ru.app.spring.paymentservice.domain.enums.PaymentStatusChangeReason;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class PaymentStatusHistoryService {

    private final PaymentStatusHistoryRepository historyRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordTransition(
            Long paymentId,
            PaymentStatus fromStatus,
            PaymentStatus toStatus,
            PaymentStatusChangeReason reason
    ){
         var history = PaymentStatusHistoryEntity.builder()
                 .paymentId(paymentId)
                 .fromStatus(fromStatus)
                 .toStatus(toStatus)
                 .changeAt(Instant.now())
                 .changeReason(reason)
                 .build();


         historyRepository.save(history);


    }

}
