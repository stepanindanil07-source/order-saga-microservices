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
    """)
    Optional<ReservationEntity> findByOrderId(
            @Param("orderId") Long orderId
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

    @Modifying
    @Query("""
        UPDATE ReservationEntity r
        SET r.status = :newStatus
        WHERE r.id = :id
        AND r.status = :currentStatus
    """)
    int changeStatusIfCurrent(
            @Param("id") Long id,
            @Param("currentStatus") ReservationStatus currentStatus,
            @Param("newStatus") ReservationStatus newStatus
    );
}
