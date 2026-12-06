package ru.app.spring.paymentservice.domain.db.entity;

import jakarta.persistence.*;
import lombok.*;
import ru.app.spring.paymentservice.domain.enums.PaymentStatus;
import ru.app.spring.paymentservice.domain.enums.PaymentStatusChangeReason;

import java.time.Instant;

@Entity
@Table(name = "payment_status_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentStatusHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "payment_id")
    private Long paymentId;

    @Column(name = "from_status")
    @Enumerated(EnumType.STRING)
    private PaymentStatus fromStatus;

    @Column(name = "to_status")
    @Enumerated(EnumType.STRING)
    private PaymentStatus toStatus;

    @Column(name = "change_at")
    private Instant changeAt;

    @Column(name = "change_reason")
    @Enumerated(EnumType.STRING)
    private PaymentStatusChangeReason changeReason;
}
