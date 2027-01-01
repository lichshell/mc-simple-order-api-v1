package org.lich.order.api.v1.model;

import org.lich.order.api.v1.util.OrderType;

import java.math.BigDecimal;
import java.time.Instant;

// Order data model
public record Order(String id, String customerId, OrderType type, BigDecimal amount, Instant createdAt) {
}
