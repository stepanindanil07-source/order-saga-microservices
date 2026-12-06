package ru.app.spring.paymentservice.domain.db.repository;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.app.spring.paymentservice.domain.db.entity.PaymentEntity;
import ru.app.spring.paymentservice.domain.enums.CurrencyType;
import ru.app.spring.paymentservice.domain.enums.PaymentStatus;

import java.math.BigDecimal;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<PaymentEntity, Long> {

    @Query("""
        SELECT p FROM PaymentEntity p
        WHERE p.idempotencyKey = :idempotencyKey
    """)
    Optional<PaymentEntity> findByIdempotencyKey(
            @Param("idempotencyKey") String idempotencyKey
    );

    @Query("""
        SELECT p FROM PaymentEntity p
        WHERE p.orderId = :orderId
   """)
    Optional<PaymentEntity> findByOrderId(
            @Param("orderId") Long orderId);

    @Query("""
        SELECT DISTINCT p FROM PaymentEntity p
        WHERE (:amount IS NULL OR  p.amount = :amount)
        AND (:ccurrencyType IS NULL OR p.currencyType = :currencyType)
        AND (:orderId IS NULL OR p.orderId = :orderId)
    """)
    Page<PaymentEntity> searchAllByFilter(
            @Param("amount") BigDecimal amount,
            @Param("currencyType") CurrencyType currencyType,
            @Param("orderId") Long orderId,
            Pageable pageable);

    @Modifying
    @Query("""
        UPDATE PaymentEntity p
        SET p.status = :newStatus
        WHERE p.id = :id
        AND p.status = :currentStatus
    """)
    int changeStatusIfCurrent(
            @Param("id") Long id,
            @Param("currentStatus") PaymentStatus currentStatus,
            @Param("newStatus")  PaymentStatus newStatus
    );

    @Query("""
        SELECT p FROM PaymentEntity p
        WHERE p.status = :status
    """)
    Page<PaymentEntity> findByStatus(
            @Param("status") PaymentStatus status,
            Pageable pageable
    );

    boolean existsByIdAndStatus(Long id, PaymentStatus status);
}
