package ru.app.spring.deliveryservice.domain.db.entity;

import jakarta.persistence.*;
import lombok.*;
import ru.app.spring.deliveryservice.domain.enums.ShipmentStatus;

import java.time.Instant;

@Entity
@Table(name = "shipment_status_history")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentStatusHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shipment_id", nullable = false)
    private Long shipmentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status")
    private ShipmentStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false)
    private ShipmentStatus toStatus;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;
}
