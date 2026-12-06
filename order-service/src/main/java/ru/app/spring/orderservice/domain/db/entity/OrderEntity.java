package ru.app.spring.orderservice.domain.db.entity;

import jakarta.persistence.*;
import lombok.*;
import ru.app.spring.orderservice.domain.enums.CancellationType;
import ru.app.spring.orderservice.domain.enums.CurrencyType;
import ru.app.spring.orderservice.domain.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "total_amount")
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency_type", nullable = false)
    @Builder.Default
    private CurrencyType currencyType = CurrencyType.RUB;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_status")
    private OrderStatus status;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "idempotency_key", length = 100)
    private String idempotencyKey;

    @Column(name = "reservation_release_pending", nullable = false)
    private boolean reservationReleasePending = false;

    @Column(name = "reservation_started_at", nullable = false)
    private LocalDateTime reservationStartedAt;

    @Column(name = "payment_pending_at")
    private LocalDateTime paymentPendingAt;

    @Column(name = "reserved_at")
    private LocalDateTime reservedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancellation_type")
    private CancellationType cancellationType;

    @Column(name = "payment_id")
    private Long paymentId;

    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, mappedBy = "orderEntity", orphanRemoval = true)
    @Builder.Default
    private List<OrderItemEntity> items = new ArrayList<>();
}
