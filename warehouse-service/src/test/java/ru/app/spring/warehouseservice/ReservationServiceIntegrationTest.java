package ru.app.spring.warehouseservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;
import ru.app.spring.warehouseservice.domain.db.entity.ProductEntity;
import ru.app.spring.warehouseservice.domain.db.entity.StockEntity;
import ru.app.spring.warehouseservice.domain.db.repository.ProductEntityRepository;
import ru.app.spring.warehouseservice.domain.db.repository.ReservationEntityRepository;
import ru.app.spring.warehouseservice.domain.db.repository.StockEntityRepository;
import ru.app.spring.warehouseservice.domain.enums.ProductStatus;
import ru.app.spring.warehouseservice.domain.enums.ReservationStatus;
import ru.app.spring.warehouseservice.domain.external.kafka.eventProcessing.ReservationCreationOutcome;
import ru.app.spring.warehouseservice.domain.external.kafka.incomingDto.OrderItemDto;
import ru.app.spring.warehouseservice.domain.service.ReservationService;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class ReservationServiceIntegrationTest extends AbstractPostgresIntegrationTest {

    private static final AtomicLong ORDER_IDS = new AtomicLong(1_000);

    @Autowired
    private ReservationService reservationService;
    @Autowired
    private ProductEntityRepository productRepository;
    @Autowired
    private StockEntityRepository stockRepository;
    @Autowired
    private ReservationEntityRepository reservationRepository;
    @Autowired
    private TransactionTemplate transactionTemplate;

    private Long productId;

    @BeforeEach
    void createProductWithStock() {
        productId = createProduct(10);
    }

    @Test
    void reserve_whenStockIsEnough_reservesAndDecreasesAvailable() {
        var result = reservationService.create(nextOrderId(), List.of(new OrderItemDto(productId, 3)));

        assertThat(result.outcome()).isEqualTo(ReservationCreationOutcome.CREATED);
        assertStock(10, 3, 7);
    }

    @Test
    void reserve_whenStockIsInsufficient_rejectsAndKeepsStock() {
        var result = reservationService.create(nextOrderId(), List.of(new OrderItemDto(productId, 11)));

        assertThat(result.outcome()).isEqualTo(ReservationCreationOutcome.REJECTED);
        assertThat(result.insufficientItems()).hasSize(1);
        assertStock(10, 0, 10);
    }

    @Test
    void reserve_sameOrderTwice_createsOnlyOneReservation() {
        long orderId = nextOrderId();

        reservationService.create(orderId, List.of(new OrderItemDto(productId, 2)));
        var second = reservationService.create(orderId, List.of(new OrderItemDto(productId, 2)));

        assertThat(second.outcome()).isEqualTo(ReservationCreationOutcome.ALREADY_EXISTS);
        assertStock(10, 2, 8);
    }

    /**
     * 50 buyers at the same moment, 10 items in stock: exactly 10 get one.
     * The stock never goes below zero: the CHECK (available >= 0) constraint and the row lock
     * taken by UPDATE stop overselling even when two threads read the same "available" value.
     */
    @Test
    void reserve_50ConcurrentOrdersForStockOf10_exactly10Succeed() throws Exception {
        int threads = 50;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger refused = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            long orderId = nextOrderId();
            pool.submit(() -> {
                try {
                    start.await();
                    var result = reservationService.create(orderId, List.of(new OrderItemDto(productId, 1)));
                    if (result.outcome() == ReservationCreationOutcome.CREATED) {
                        succeeded.incrementAndGet();
                    } else {
                        refused.incrementAndGet();
                    }
                } catch (Exception e) {
                    // the DB constraint rolled the transaction back: also a refusal
                    refused.incrementAndGet();
                } finally {
                    done.countDown();
                }
                return null;
            });
        }

        start.countDown();
        assertThat(done.await(60, TimeUnit.SECONDS)).isTrue();
        pool.shutdown();

        assertThat(succeeded.get()).isEqualTo(10);
        assertThat(refused.get()).isEqualTo(40);
        assertStock(10, 10, 0);
    }

    @Test
    void commit_afterPayment_writesOffStockOnce() {
        long orderId = nextOrderId();
        reservationService.create(orderId, List.of(new OrderItemDto(productId, 3)));

        boolean first = transactionTemplate.execute(s -> reservationService.commit(orderId));
        boolean second = transactionTemplate.execute(s -> reservationService.commit(orderId));

        assertThat(first).isTrue();
        assertThat(second).isFalse();
        assertStock(7, 0, 7);
        assertThat(reservationRepository.findByOrderId(orderId).orElseThrow().getStatus())
                .isEqualTo(ReservationStatus.COMMITTED);
    }

    @Test
    void release_afterCommit_doesNotReturnStock() {
        long orderId = nextOrderId();
        reservationService.create(orderId, List.of(new OrderItemDto(productId, 3)));
        transactionTemplate.execute(s -> reservationService.commit(orderId));

        transactionTemplate.execute(s -> reservationService.release(orderId));

        assertStock(7, 0, 7);
    }

    @Test
    void release_twice_returnsStockOnlyOnce() {
        long orderId = nextOrderId();
        reservationService.create(orderId, List.of(new OrderItemDto(productId, 3)));

        transactionTemplate.execute(s -> reservationService.release(orderId));
        var second = transactionTemplate.execute(s -> reservationService.release(orderId));

        assertThat(second.reservationStatus()).isEqualTo(ReservationStatus.RELEASED);
        assertStock(10, 0, 10);
    }

    private Long createProduct(int quantity) {
        return transactionTemplate.execute(status -> {
            var product = productRepository.save(ProductEntity.builder()
                    .name("Test product")
                    .sku("SKU-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                    .price(new BigDecimal("100.00"))
                    .status(ProductStatus.ACTIVE)
                    .idempotencyKey(UUID.randomUUID().toString())
                    .build());

            stockRepository.save(new StockEntity(null, quantity, 0, quantity, product));
            return product.getId();
        });
    }

    private void assertStock(int quantity, int reserved, int available) {
        var stock = stockRepository.findById(productId).orElseThrow();
        assertThat(stock.getQuantity()).as("quantity").isEqualTo(quantity);
        assertThat(stock.getReserved()).as("reserved").isEqualTo(reserved);
        assertThat(stock.getAvailable()).as("available").isEqualTo(available);
    }

    private static long nextOrderId() {
        return ORDER_IDS.incrementAndGet();
    }
}
