package ru.app.spring.paymentservice.domain.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.app.spring.paymentservice.domain.db.entity.PaymentStatusHistoryEntity;

public interface PaymentStatusHistoryRepository extends JpaRepository<PaymentStatusHistoryEntity, Long> {
}
