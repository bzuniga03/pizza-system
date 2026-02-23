package org.example.pizzasystem.startup;

import io.littlehorse.sdk.common.proto.LittleHorseGrpc.LittleHorseBlockingStub;
import org.example.pizzasystem.workflow.PizzaOrderWorkflow;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class RegisterWorkflowRunner implements ApplicationRunner {

    private final LittleHorseBlockingStub littleHorseBlockingStub;

    public RegisterWorkflowRunner(LittleHorseBlockingStub littleHorseBlockingStub) {
        this.littleHorseBlockingStub = littleHorseBlockingStub;
    }

    @Override
    public void run(ApplicationArguments args) {
        PizzaOrderWorkflow.getWorkflow().registerWfSpec(littleHorseBlockingStub);
    }
}
