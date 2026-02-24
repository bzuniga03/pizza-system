package org.example.pizzasystem.startup;

import io.littlehorse.sdk.common.proto.LittleHorseGrpc.LittleHorseBlockingStub;
import io.littlehorse.sdk.common.proto.PutExternalEventDefRequest;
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
        littleHorseBlockingStub.putExternalEventDef(
                PutExternalEventDefRequest.newBuilder()
                        .setName(PizzaOrderWorkflow.PAYMENT_VALIDATED_EVENT)
                        .build());
        littleHorseBlockingStub.putExternalEventDef(
                PutExternalEventDefRequest.newBuilder()
                        .setName(PizzaOrderWorkflow.PAYMENT_CANCELED_EVENT)
                        .build());
        PizzaOrderWorkflow.getWorkflow().registerWfSpec(littleHorseBlockingStub);
    }
}
