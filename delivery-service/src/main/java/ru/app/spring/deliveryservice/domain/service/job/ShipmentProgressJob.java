package ru.app.spring.deliveryservice.domain.service.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.app.spring.deliveryservice.domain.db.repository.ShipmentRepository;
import ru.app.spring.deliveryservice.domain.enums.ShipmentStatus;
import ru.app.spring.deliveryservice.domain.service.ShipmentService;

import java.time.Duration;
import java.time.Instant;

/**
 * Simulates the courier: a shipment that has been CREATED long enough gets DISPATCHED,
 * a DISPATCHED one gets DELIVERED. There is no real carrier integration.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ShipmentProgressJob {

    private final ShipmentRepository shipmentRepository;
    private final ShipmentService shipmentService;

    @Value("${delivery.progress.dispatch-after-seconds:10}")
    private long dispatchAfterSeconds;

    @Value("${delivery.progress.deliver-after-seconds:10}")
    private long deliverAfterSeconds;

    @Value("${delivery.progress.batch.size:30}")
    private int batchSize;

    @Scheduled(fixedDelayString = "${delivery.progress.job.fixed-delay.ms:3000}")
    public void progressShipments() {
        move(ShipmentStatus.CREATED, ShipmentStatus.DISPATCHED, dispatchAfterSeconds);
        move(ShipmentStatus.DISPATCHED, ShipmentStatus.DELIVERED, deliverAfterSeconds);
    }

    private void move(ShipmentStatus from, ShipmentStatus to, long afterSeconds) {
        var before = Instant.now().minus(Duration.ofSeconds(afterSeconds));

        for (Long id : shipmentRepository.findIdsInStatusSince(from, before, batchSize)) {
            try {
                shipmentService.advance(id, from, to);
            } catch (RuntimeException e) {
                // one broken shipment must not stop the others
                log.error("Could not move shipment {} from {} to {}", id, from, to, e);
            }
        }
    }
}
