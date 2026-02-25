package org.example.pizzasystem.worker;

import io.littlehorse.sdk.worker.LHTaskMethod;
import io.littlehorse.sdk.worker.WorkerContext;
import org.example.pizzasystem.domain.Order;
import org.example.pizzasystem.domain.OrderStatus;
import org.example.pizzasystem.domain.PizzaSize;
import org.example.pizzasystem.domain.PizzaType;
import org.example.pizzasystem.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import static java.util.UUID.*;

@Component
public class PizzaOrderTask {

    private static final Logger log = LoggerFactory.getLogger(PizzaOrderTask.class);

    private static final double PREP_FAILURE_PROBABILITY = 0.5;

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
    public String createOrder(String orderId, String pizzaType, String size, WorkerContext workerContext) {
        log.info("Created order {}: {} {}", orderId, pizzaType, size);
        Order order = new Order();
        order.setId(fromString(orderId));
        order.setPizzaType(PizzaType.valueOf(pizzaType));
        order.setSize(PizzaSize.valueOf(size));
        order.setStatus(OrderStatus.CREATED);
        order.setWfRunId(workerContext.getWfRunId().getId());
        orderService.saveOrder(order);
        return "created";
    }

    @LHTaskMethod("get-duration")
    public int getDuration(String size, String type) {
        int base = "prep".equals(type) ? 1 : 2;
        return switch (PizzaSize.valueOf(size)) {
            case SMALL -> base;
            case MEDIUM -> base + 1;
            case LARGE -> base + 2;
        };
    }

    @LHTaskMethod("confirm-payment")
    public String confirmPayment(String orderId) {
        log.info("Payment confirmed for {}", orderId);
        sleep(1);
        orderService.markOrderPaid(orderId);
        return "paid";
    }

    @LHTaskMethod("cancel-order")
    public String cancelOrder(String orderId) {
        log.info("Canceling order {}", orderId);
        orderService.cancelOrder(orderId);
        return "canceled";
    }

    @LHTaskMethod("notify-order-failed")
    public String notifyOrderFailed(String orderId) {
        log.warn("Notifying order {} failed", orderId);
        return "notified";
    }

    @LHTaskMethod("prepare-pizza")
    public String preparePizza(String orderId, int durationSeconds) {
        if (ThreadLocalRandom.current().nextDouble() < PREP_FAILURE_PROBABILITY) {
            log.warn("Prepare pizza failed randomly for order {}", orderId);
            throw new RuntimeException("Prepare pizza failed (random failure)");
        }
        log.info("Preparing pizza for {} ({}s)", orderId, durationSeconds);
        sleep(durationSeconds);
        orderService.updateOrderStatus(orderId, OrderStatus.PREPARING);
        return "prepared";
    }

    @LHTaskMethod("bake-pizza")
    public String bakePizza(String orderId, int durationSeconds) {
        log.info("Baking pizza for {} ({}s)", orderId, durationSeconds);
        sleep(durationSeconds);
        orderService.updateOrderStatus(orderId, OrderStatus.BAKED);
        return "baked";
    }

    @LHTaskMethod("deliver-pizza")
    public String deliverPizza(String orderId) {
        log.info("Delivered pizza for {}", orderId);
        orderService.updateOrderStatus(orderId, OrderStatus.DELIVERED);
        return "delivered";
    }
}
