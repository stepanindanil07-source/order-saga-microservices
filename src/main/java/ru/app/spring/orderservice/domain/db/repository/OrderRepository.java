package ru.app.spring.orderservice.domain.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.app.spring.orderservice.domain.db.entity.OrderEntity;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

}
