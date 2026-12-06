package ru.app.spring.deliveryservice;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import ru.app.spring.deliveryservice.domain.enums.OutboxEventType;
import ru.app.spring.deliveryservice.domain.enums.ShipmentStatus;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxEventTypeTest {

    @ParameterizedTest
    @EnumSource(ShipmentStatus.class)
    void forStatus_everyShipmentStatus_hasItsOwnEventType(ShipmentStatus status) {
        assertThat(OutboxEventType.forStatus(status).name()).isEqualTo("SHIPMENT_" + status.name());
    }
}
