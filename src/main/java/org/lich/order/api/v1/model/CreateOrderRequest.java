package org.lich.order.api.v1.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.lich.order.api.v1.util.OrderType;

import java.math.BigDecimal;

// inbound traffic type
public record CreateOrderRequest(
        @NotBlank String customerId,
        @NotNull OrderType type,
        @NotNull @Positive BigDecimal amount) {
}
