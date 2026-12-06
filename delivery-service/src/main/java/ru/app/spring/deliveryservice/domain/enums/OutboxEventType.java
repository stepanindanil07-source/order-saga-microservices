package ru.app.spring.deliveryservice.domain.enums;

public enum OutboxEventType {
    SHIPMENT_CREATED,
    SHIPMENT_DISPATCHED,
    SHIPMENT_DELIVERED,
    SHIPMENT_CANCELLED;

    public static OutboxEventType forStatus(ShipmentStatus status) {
        return switch (status) {
            case CREATED -> SHIPMENT_CREATED;
            case DISPATCHED -> SHIPMENT_DISPATCHED;
            case DELIVERED -> SHIPMENT_DELIVERED;
            case CANCELLED -> SHIPMENT_CANCELLED;
        };
    }
}
