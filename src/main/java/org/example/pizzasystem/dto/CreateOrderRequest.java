package org.example.pizzasystem.dto;

import jakarta.validation.constraints.NotNull;
import org.example.pizzasystem.domain.PizzaSize;
import org.example.pizzasystem.domain.PizzaType;

import java.util.UUID;

public record CreateOrderRequest(
        @NotNull UUID orderId,
        @NotNull PizzaType pizzaType,
        @NotNull PizzaSize size
) {
}
