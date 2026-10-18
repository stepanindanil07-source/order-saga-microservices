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

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    @Query("""
       SELECT DISTINCT o FROM OrderEntity o
       LEFT JOIN o.items i
       WHERE (:customerId IS NULL OR o.customerId = :customerId)
       AND (:status IS NULL OR o.status = :status)
       AND (:productsIds IS NULL OR i.productId = :productsIds)
       AND (:quantities IS NULL OR i.quantity = :quantity)
    """)
    Page<OrderEntity> searchAllByFilter(
            @Param("customerId") Long customerId,
            @Param("productsIds") Long productsIds,
            @Param("quantities") Integer quantity,
            @Param("status") OrderStatus status,
            Pageable pageable
    );
}
