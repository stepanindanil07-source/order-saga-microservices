package ru.app.spring.orderservice.domain.db.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.app.spring.orderservice.domain.db.entity.OrderEntity;
import ru.app.spring.orderservice.domain.enums.OrderStatus;

import java.util.HashMap;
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

    @Query("SELECT o FROM OrderEntity o LEFT JOIN FETCH o.items WHERE o.id = :id")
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

}
