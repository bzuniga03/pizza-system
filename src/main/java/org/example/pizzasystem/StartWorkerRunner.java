package org.example.pizzasystem;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class StartWorkerRunner implements ApplicationRunner {

    private final PizzaOrderWorker pizzaOrderWorker;

    public StartWorkerRunner(PizzaOrderWorker pizzaOrderWorker) {
        this.pizzaOrderWorker = pizzaOrderWorker;
    }

    @Override
    public void run(ApplicationArguments args) {
        pizzaOrderWorker.start();
    }
}
