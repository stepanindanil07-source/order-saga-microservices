package ru.app.spring.warehouseservice.domain.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.app.spring.warehouseservice.domain.db.entity.WarehouseOutboxEventEntity;

public interface WarehouseOutboxEventRepository extends JpaRepository<WarehouseOutboxEventEntity, Long> {
}
