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
        boolean paid,
        String wfRunId,
        Instant createdAt
) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getPizzaType(),
                order.getSize(),
                order.getStatus(),
                order.isPaid(),
                order.getWfRunId(),
                order.getCreatedAt()
        );
    }

    public static OrderResponse from(CreateOrderRequest request, String wfRunId) {
        return new OrderResponse(
                request.orderId(),
                request.pizzaType(),
                request.size(),
                OrderStatus.CREATED,
                false,
                wfRunId,
                Instant.now()
        );
    }
}
