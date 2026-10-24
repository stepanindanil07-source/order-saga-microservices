package ru.app.spring.warehouseservice.domain.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.app.spring.warehouseservice.domain.db.entity.ReservationEntity;
import ru.app.spring.warehouseservice.domain.enums.ReservationStatus;

import java.util.Optional;

public interface ReservationEntityRepository extends JpaRepository<ReservationEntity, Long> {

    @Query("""
       SELECT r FROM ReservationEntity r
       LEFT JOIN FETCH r.reservedItems
       WHERE r.orderId = :orderId
       AND r.idempotencyKey = :idempotencyKey
    """)
    Optional<ReservationEntity> findByOrderIdAndIdempotencyKey(
            @Param("orderId") Long orderId,
            @Param("idempotencyKey") String idempotencyKey
    );

    @Modifying
    @Query("""
        UPDATE ReservationEntity r
        SET r.status = :status
        WHERE r.id = :id
        
""")
    void changeToReleased(
            @Param("id") Long id,
            @Param("status")ReservationStatus status
            );
}
