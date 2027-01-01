package org.lich.order.api.v1.controller;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.lich.order.api.v1.model.CreateOrderRequest;
import org.lich.order.api.v1.service.NotificationPublisher;
import org.lich.order.api.v1.model.Order;
import org.lich.order.api.v1.util.OrderType;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

class OrderControllerTest {

    private final NotificationPublisher publisher = Mockito.mock(NotificationPublisher.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final OrderController controller = new OrderController(publisher, registry);


    private double placed(OrderType type) {
        return registry.get("orders.placed").tag("type", type.name()).counter().count();
    }

    @Test
    void registersACounterAtZeroForEveryType() {
        for (OrderType type : OrderType.values()) {
            assertThat(placed(type)).isZero();
        }
    }

    @Test
    void createStoresCountsAndPublishes() {
        var response = controller.create(new CreateOrderRequest("c-1", OrderType.BOOKS, BigDecimal.TEN));
        Order order = response.getBody();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().getLocation()).hasToString("/api/orders/" + order.id());
        assertThat(controller.list()).containsExactly(order);
        assertThat(controller.get(order.id()).getBody()).isEqualTo(order);
        assertThat(placed(OrderType.BOOKS)).isEqualTo(1);
        assertThat(placed(OrderType.GROCERY)).isZero();
        verify(publisher).publish(order);
    }

    @Test
    void unknownOrderIsNotFound() {
        assertThat(controller.get("missing").getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

}