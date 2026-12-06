package ru.app.spring.warehouseservice.domain.db.entity;

import jakarta.persistence.*;
import lombok.*;
import ru.app.spring.warehouseservice.domain.enums.ReservationStatus;

import java.util.ArrayList;
import java.util.List;


@Entity
@Table(name = "reservations",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_reservations_order_id",
                        columnNames = "order_id"
                )
        })
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class ReservationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", unique = true, nullable = false)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "reservation_status", nullable = false)
    private ReservationStatus status;

    @Column(name = "order_id")
    private Long orderId;

    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, mappedBy = "reservationEntity", orphanRemoval = true)
    @Builder.Default
    private List<ReservedItemEntity> reservedItems = new ArrayList<>();



}
