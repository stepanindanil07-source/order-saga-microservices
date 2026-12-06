package ru.app.spring.orderservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.app.spring.orderservice.domain.db.entity.OrderEntity;
import ru.app.spring.orderservice.domain.db.entity.OrderItemEntity;
import ru.app.spring.orderservice.domain.exception.customException.OrderedProductDeactivatedOnWarehouse;
import ru.app.spring.orderservice.domain.external.dto.WarehouseDto.ProductResponseDto;
import ru.app.spring.orderservice.domain.external.enums.ProductStatus;
import ru.app.spring.orderservice.domain.service.OrderService;
import ru.app.spring.orderservice.domain.service.WarehouseGatewayService;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderTotalCalculationTest {

    @Mock
    private WarehouseGatewayService warehouseGatewayService;

    @InjectMocks
    private OrderService orderService;

    @Test
    void calculateTotal_takesPricesFromWarehouseAndSumsAllItems() {
        when(warehouseGatewayService.getStatusOfProducts(1L))
                .thenReturn(product(1L, "1500.00", ProductStatus.ACTIVE));
        when(warehouseGatewayService.getStatusOfProducts(2L))
                .thenReturn(product(2L, "99.99", ProductStatus.ACTIVE));

        var order = order(item(1L, 2), item(2L, 3));

        orderService.validateOrderItemsAndCalculateTotal(order);

        // 2 * 1500.00 + 3 * 99.99 = 3299.97
        assertThat(order.getTotalAmount()).isEqualByComparingTo("3299.97");
        assertThat(order.getItems().get(0).getUnitPrice()).isEqualByComparingTo("1500.00");
        assertThat(order.getItems().get(1).getUnitPrice()).isEqualByComparingTo("99.99");
    }

    @Test
    void calculateTotal_whenProductIsDeactivated_rejectsOrder() {
        when(warehouseGatewayService.getStatusOfProducts(1L))
                .thenReturn(product(1L, "10.00", ProductStatus.DEACTIVATED));

        var order = order(item(1L, 1));

        assertThatThrownBy(() -> orderService.validateOrderItemsAndCalculateTotal(order))
                .isInstanceOf(OrderedProductDeactivatedOnWarehouse.class)
                .hasMessageContaining("id= 1");
    }

    private static ProductResponseDto product(Long id, String price, ProductStatus status) {
        return new ProductResponseDto(id, "Product " + id, "SKU-" + id, new BigDecimal(price), status);
    }

    private static OrderItemEntity item(Long productId, int quantity) {
        return OrderItemEntity.builder().productId(productId).quantity(quantity).build();
    }

    private static OrderEntity order(OrderItemEntity... items) {
        return OrderEntity.builder().customerId(1L).items(List.of(items)).build();
    }
}
