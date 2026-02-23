package org.example.pizzasystem.worker;

import io.littlehorse.sdk.worker.LHTaskMethod;
import org.example.pizzasystem.domain.OrderStatus;
import org.example.pizzasystem.service.OrderService;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class PizzaOrderTask {

    private final OrderService orderService;

    public PizzaOrderTask(OrderService orderService) {
        this.orderService = orderService;
    }

    private static void sleep(int seconds) {
        try {
            TimeUnit.SECONDS.sleep(seconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    @LHTaskMethod("create-order")
    public String createOrder(String orderId, String pizzaType, String size) {
        System.out.println("Created order " + orderId + ": " + pizzaType + " " + size);
        sleep(1);
        orderService.updateOrderStatus(orderId, OrderStatus.CREATED);
        return "created";
    }

    @LHTaskMethod("confirm-payment")
    public String confirmPayment(String orderId) {
        System.out.println("Payment confirmed for " + orderId);
        sleep(1);
        orderService.updateOrderStatus(orderId, OrderStatus.PAYMENT_CONFIRMED);
        return "paid";
    }

    @LHTaskMethod("prepare-pizza")
    public String preparePizza(String orderId) {
        System.out.println("Preparing pizza for " + orderId);
        sleep(2);
        orderService.updateOrderStatus(orderId, OrderStatus.PREPARING);
        return "prepared";
    }

    @LHTaskMethod("bake-pizza")
    public String bakePizza(String orderId) {
        System.out.println("Baking pizza for " + orderId);
        sleep(3);
        orderService.updateOrderStatus(orderId, OrderStatus.BAKED);
        return "baked";
    }

    @LHTaskMethod("deliver-pizza")
    public String deliverPizza(String orderId) {
        System.out.println("Delivered pizza for " + orderId);
        orderService.updateOrderStatus(orderId, OrderStatus.DELIVERED);
        return "delivered";
    }
}
