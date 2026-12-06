package ru.app.spring.warehouseservice.domain.db.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.app.spring.warehouseservice.domain.db.entity.StockEntity;

public interface StockEntityRepository extends JpaRepository<StockEntity, Long> {

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        UPDATE StockEntity s 
        SET s.quantity = s.quantity + :quantity,
            s.available = s.available + :quantity
        WHERE s.id =:id 
    """)
    void addQuantity(
            @Param("id") Long id,
            @Param("quantity") Integer quantity
    );

    @Modifying()
    @Query("""
        UPDATE StockEntity s 
        SET s.reserved = s.reserved + :reserved,
            s.available = s.available - :reserved
        WHERE s.id =:id 
    """)
    void changeRemainsForReservation(
            @Param("id") Long id,
            @Param("reserved") Integer reserved
    );

    @Modifying()
    @Query("""
        UPDATE StockEntity s 
        SET s.reserved = s.reserved - :reserved,
            s.available = s.available + :reserved
        WHERE s.id =:id 
    """)
    void changeRemainsForReleased(
            @Param("id") Long id,
            @Param("reserved") Integer reserved
    );


    @Modifying
    @Query("""
        UPDATE StockEntity s
        SET s.quantity = s.quantity - :quantity,
            s.reserved = s.reserved - :quantity
        WHERE s.id = :id
        AND s.reserved >= :quantity
    """)
    int commitReserved(
            @Param("id") Long id,
            @Param("quantity") Integer quantity
    );
}
