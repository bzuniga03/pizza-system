package org.example.pizzasystem.config;

import io.littlehorse.sdk.common.config.LHConfig;
import io.littlehorse.sdk.common.proto.LittleHorseGrpc.LittleHorseBlockingStub;
import org.example.pizzasystem.service.OrderService;
import org.example.pizzasystem.worker.PizzaOrderWorker;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LittleHorseConfig {

    @Bean
    public LHConfig lhConfig() {
        return new LHConfig();
    }

    @Bean
    public LittleHorseBlockingStub littleHorseBlockingStub(LHConfig lhConfig) {
        return lhConfig.getBlockingStub();
    }

    @Bean
    public PizzaOrderWorker pizzaOrderWorker(LHConfig lhConfig, OrderService orderService) {
        return new PizzaOrderWorker(lhConfig, orderService);
    }
}
