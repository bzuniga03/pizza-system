package org.example.pizzasystem.worker;

import io.littlehorse.sdk.common.config.LHConfig;
import io.littlehorse.sdk.worker.LHTaskWorker;
import org.example.pizzasystem.service.OrderService;

import java.util.ArrayList;
import java.util.List;

public class PizzaOrderWorker {
    private static final List<String> TASKS = List.of(
            "create-order", "confirm-payment", "get-duration", "cancel-order", "prepare-pizza", "bake-pizza", "deliver-pizza", "notify-order-failed");
    private final List<LHTaskWorker> workers = new ArrayList<>();

    public PizzaOrderWorker(LHConfig config, OrderService orderService) {
        PizzaOrderTask pizzaOrderTask = new PizzaOrderTask(orderService);

        TASKS.forEach(task -> workers.add(new LHTaskWorker(pizzaOrderTask, task, config)));
    }

    public void start() {
        workers.forEach(worker -> {
            worker.registerTaskDef();
            worker.start();
        });
    }
}
