package org.example.pizzasystem.dto;

import org.example.pizzasystem.domain.PizzaSize;
import org.example.pizzasystem.domain.PizzaType;

public record CreateOrderRequest(
        PizzaType pizzaType,
        PizzaSize size

) {
}
