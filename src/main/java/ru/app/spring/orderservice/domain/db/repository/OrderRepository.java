package ru.app.spring.orderservice.domain.db.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.app.spring.orderservice.domain.db.entity.OrderEntity;
import ru.app.spring.orderservice.domain.enums.CancellationType;
import ru.app.spring.orderservice.domain.enums.OrderStatus;
import ru.app.spring.orderservice.domain.external.dto.PaymentServiceDro.PaymentStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    @Query("""
        SELECT DISTINCT o FROM OrderEntity o
        LEFT JOIN o.items i
        WHERE (:customerId IS NULL OR o.customerId = :customerId)
        AND (:status IS NULL OR o.status = :status)
    """)
    Page<OrderEntity> searchAllByFilter(
            @Param("customerId") Long customerId,
            @Param("status") OrderStatus status,
            Pageable pageable
    );

    @Query("""
        SELECT o FROM OrderEntity o 
        LEFT JOIN FETCH o.items 
        WHERE o.id = :id""")
    Optional<OrderEntity> findWithItems(@Param("id") Long id);

    @Query("""
        SELECT o FROM OrderEntity o
        LEFT JOIN FETCH o.items
        WHERE o.customerId = :customerId
        AND o.idempotencyKey = :idempotencyKey
    """)
    Optional<OrderEntity> findByCustomerIdAndIdempotencyKey(
            @Param("customerId") Long customerId,
            @Param("idempotencyKey") String idempotencyKey
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE OrderEntity o
        SET o.status = :newStatus,
            o.reservationReleasePending = :releasePending
        WHERE o.id = :id
          AND o.status = :currentStatus
    """)
    int changeStatusIfCurrent(
            @Param("id") Long id,
            @Param("currentStatus") OrderStatus currentStatus,
            @Param("newStatus") OrderStatus newStatus,
            @Param("releasePending") boolean releasePending
    );

    Page<OrderEntity> findByStatusAndReservationReleasePendingTrue(OrderStatus status, Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE OrderEntity o
        SET o.status = :newStatus,
            o.reservationReleasePending = :releasePending,
            o.reservationStartedAt = :reservationStartedAt
        WHERE o.id = :id
          AND o.status = :currentStatus
    """)
    int startReservationIfCreated(
            @Param("id") Long id,
            @Param("currentStatus") OrderStatus currentStatus,
            @Param("newStatus") OrderStatus newStatus,
            @Param("releasePending") boolean releasePending,
            @Param("reservationStartedAt" )LocalDateTime reservationStartedAt
    );

    @Query("""
        SELECT o FROM OrderEntity o
        WHERE o.status = :status
        AND o.reservationStartedAt <= :timeout
    """)

    Page<OrderEntity> findByStatusAndReservationStartedAtBefore(
            @Param("status") OrderStatus status,
            @Param("timeout") LocalDateTime timeout,
            Pageable pageable);


    @Query("""
        SELECT o FROM OrderEntity o
        WHERE o.status = :status
        AND o.paymentPendingAt <= :timeout
    """)
    Page<OrderEntity> findAllWithPaymentPendingStatusTimeout(
            @Param("status")  OrderStatus status,
            @Param("timeout") LocalDateTime timeout,
            Pageable pageable
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE OrderEntity o
        SET o.status = :newStatus,
            o.reservationReleasePending = :releasePending,
            o.paymentPendingAt = :updatedAt
        WHERE o.id = :id
          AND o.status = :currentStatus
    """)
    int markPaymentPending(
            @Param("id") Long id,
            @Param("currentStatus") OrderStatus currentStatus,
            @Param("newStatus") OrderStatus newStatus,
            @Param("releasePending") boolean releasePending,
            @Param("updatedAt") LocalDateTime updatedAt
    );

    @Modifying
    @Query("""
    UPDATE OrderEntity o
    SET o.status = :newStatus,
        o.reservationReleasePending = :releasePending,
        o.paymentPendingAt = null,
        o.reservedAt = :reservedAt
    WHERE o.id = :id
      AND o.status = :currentStatus
""")
    int changeStatusToReservedAndClearPaymentPendingAt(
            @Param("id") Long id,
            @Param("currentStatus") OrderStatus currentStatus,
            @Param("newStatus") OrderStatus newStatus,
            @Param("releasePending") boolean releasePending,
            @Param("reservedAt")  LocalDateTime reservedAt
    );

    @Modifying
    @Query("""
    UPDATE OrderEntity o
    SET o.status = :newStatus,
        o.reservationReleasePending = :releasePending,
        o.paymentPendingAt = null
    WHERE o.id = :id
      AND o.status = :currentStatus
""")
    int changeStatusToPaidAndClearPaymentPendingAt(
            @Param("id") Long id,
            @Param("currentStatus") OrderStatus currentStatus,
            @Param("newStatus") OrderStatus newStatus,
            @Param("releasePending") boolean releasePending
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE OrderEntity o
        SET o.status = :newStatus,
            o.reservationReleasePending = :releasePending,
            o.reservedAt = :reservedAt
        WHERE o.id = :id
          AND o.status = :currentStatus
    """)
    int markReserved(
            @Param("id") Long id,
            @Param("currentStatus") OrderStatus currentStatus,
            @Param("newStatus") OrderStatus newStatus,
            @Param("releasePending") boolean releasePending,
            @Param("reservedAt")  LocalDateTime reservedAt
    );

    @Query("""
        SELECT o FROM OrderEntity o
        WHERE o.status = :status
        AND o.reservedAt <= :timeout
    """)
    Page<OrderEntity> findAllWithReservedStatusTimeout(
            @Param("status") OrderStatus status ,
            @Param("timeout") LocalDateTime timeout ,
            Pageable pageable
    );

    @Query("""
        SELECT o FROM OrderEntity o
        WHERE o.status = :status
    """)
    Page<OrderEntity> findByStatus(
            @Param("status") OrderStatus status,
            Pageable pageable
    );

    @Modifying
    @Query("""
        UPDATE OrderEntity o
        SET o.paymentId = :paymentId
        WHERE o.id = :id
    """)
    int setPaymentId(
            @Param("id") Long id,
            @Param("paymentId") Long paymentId
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE OrderEntity o
        SET o.status = :newStatus,
            o.reservationReleasePending = :releasePending,
            o.cancellationType = :cancellationType
        WHERE o.id = :id
          AND o.status = :currentStatus
    """)
    int changeStatusToCancelling(
            @Param("id") Long id,
            @Param("currentStatus") OrderStatus currentStatus,
            @Param("newStatus") OrderStatus newStatus,
            @Param("releasePending") boolean releasePending,
            @Param("cancellationType")CancellationType cancellationType
            );

    @Modifying()
    @Query("""
        UPDATE OrderEntity o
        SET o.reservationReleasePending = :flag
        WHERE o.id = :id
    """)
    int markReleasePendingFalse(
            @Param("id") Long id,
            @Param("flag") boolean flag
    );

    List<OrderEntity> id(Long id);
}
