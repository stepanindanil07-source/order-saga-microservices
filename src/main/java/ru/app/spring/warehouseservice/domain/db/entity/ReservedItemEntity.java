package ru.app.spring.warehouseservice.domain.db.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
@Entity
@Table(name = "reserved_items")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class ReservedItemEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "reserved_products")
    private Integer reserved;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "reservation_id",nullable = false)
    private ReservationEntity reservationEntity;
}
