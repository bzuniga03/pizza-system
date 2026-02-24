package org.example.pizzasystem.dto;

import org.example.pizzasystem.domain.Order;
import org.example.pizzasystem.domain.OrderStatus;
import org.example.pizzasystem.domain.PizzaSize;
import org.example.pizzasystem.domain.PizzaType;

import java.time.Instant;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        PizzaType pizzaType,
        PizzaSize size,
        OrderStatus status,
        String wfRunId,
        Instant createdAt
) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getPizzaType(),
                order.getSize(),
                order.getStatus(),
                order.getWfRunId(),
                order.getCreatedAt()
        );
    }
}
