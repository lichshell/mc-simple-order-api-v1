package org.lich.order.api.v1.controller;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.lich.order.api.v1.model.CreateOrderRequest;
import org.lich.order.api.v1.service.NotificationPublisher;
import org.lich.order.api.v1.model.Order;
import org.lich.order.api.v1.util.OrderType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    // data in memory
    private final Map<String, Order> orders = new ConcurrentHashMap<>();
    private final Map<OrderType, Counter> placed = new EnumMap<>(OrderType.class);
    private final NotificationPublisher publisher;

    /**
     *
     * @param publisher
     * @param registry
     * @Desc : Registered at 0 up front so increase() does not miss the first order.
     *         Remember that "orders.created" is Prometheus reserves the _created suffix.
     */
    OrderController(NotificationPublisher publisher, MeterRegistry registry) {
        this.publisher = publisher;
        for (OrderType type : OrderType.values()) {
            // manages all the meters
            placed.put(type, Counter.builder("orders.placed").tag("type", type.name()).register(registry));
        }
    }

    @PostMapping
    ResponseEntity<Order> create(@Valid @RequestBody CreateOrderRequest request) {
        Order order = new Order(UUID.randomUUID().toString(), request.customerId(),
                request.type(), request.amount(), Instant.now());
        orders.put(order.id(), order);
        placed.get(order.type()).increment();
        log.info("Order created orderId={} type={}", order.id(), order.type());
        publisher.publish(order);
        return ResponseEntity.created(URI.create("/api/orders/" + order.id())).body(order);
    }

    @GetMapping
    Collection<Order> list() {
        return orders.values();
    }

    @GetMapping("/{id}")
    ResponseEntity<Order> get(@PathVariable("id") String id) {
        return ResponseEntity.of(java.util.Optional.ofNullable(orders.get(id)));
    }
}
