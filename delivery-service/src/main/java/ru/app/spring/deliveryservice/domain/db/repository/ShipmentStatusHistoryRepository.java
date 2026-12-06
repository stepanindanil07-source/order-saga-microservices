package ru.app.spring.deliveryservice.domain.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.app.spring.deliveryservice.domain.db.entity.ShipmentStatusHistoryEntity;

import java.util.List;

public interface ShipmentStatusHistoryRepository extends JpaRepository<ShipmentStatusHistoryEntity, Long> {

    List<ShipmentStatusHistoryEntity> findByShipmentIdOrderById(Long shipmentId);
}
