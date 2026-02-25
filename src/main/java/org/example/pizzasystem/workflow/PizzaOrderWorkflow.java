package org.example.pizzasystem.workflow;

import io.littlehorse.sdk.common.proto.VariableMutationType;
import io.littlehorse.sdk.wfsdk.*;

public class PizzaOrderWorkflow {

    public static final String WF_SPEC_NAME = "pizza-order";
    public static final String PAYMENT_VALIDATED_EVENT = "payment-validated";
    public static final String PAYMENT_CANCELED_EVENT = "payment-canceled";

    public static Workflow getWorkflow() {
        return Workflow.newWorkflow(WF_SPEC_NAME, PizzaOrderWorkflow::wfLogic);
    }

    static void wfLogic(WorkflowThread orderWorkflow) {
        WfRunVariable orderId = orderWorkflow.declareStr("order-id").required().searchable();
        WfRunVariable pizzaType = orderWorkflow.declareStr("pizza-type").required();
        WfRunVariable size = orderWorkflow.declareStr("size").required();
        WfRunVariable paymentResult = orderWorkflow.declareStr("payment-result");
        WfRunVariable prepDuration = orderWorkflow.declareInt("prep-duration");
        WfRunVariable bakeDuration = orderWorkflow.declareInt("bake-duration");
        WfRunVariable prepType = orderWorkflow.declareStr("prep-type").withDefault("prep");
        WfRunVariable bakeType = orderWorkflow.declareStr("bake-type").withDefault("bake");

        orderWorkflow.execute("create-order", orderId, pizzaType, size);
        orderWorkflow.registerInterruptHandler(PAYMENT_CANCELED_EVENT, handler -> handler.execute("cancel-order", orderId));
        orderWorkflow.waitForEvent(PAYMENT_VALIDATED_EVENT);
        paymentResult.assign(orderWorkflow.execute("confirm-payment", orderId));

        orderWorkflow.doIf(paymentResult.isEqualTo("paid"), handler -> {
            TaskNodeOutput preparationDuration = handler.execute("get-duration", size, prepType);

            prepDuration.assign(preparationDuration);
            WfRunVariable prepFailed = handler.declareBool("prep-failed-flag").withDefault(false);
            TaskNodeOutput preparePizzaOutput = handler.execute("prepare-pizza", orderId, prepDuration).withRetries(3);
            handler.handleError(preparePizzaOutput, errorHandler -> {
                errorHandler.execute("cancel-order", orderId);
                errorHandler.mutate(prepFailed, VariableMutationType.ASSIGN, true);
            });

            handler.doIf(prepFailed.isEqualTo(false), successHandler -> {
                TaskNodeOutput bakingDuration = successHandler.execute("get-duration", size, bakeType);
                bakeDuration.assign(bakingDuration);
                successHandler.execute("bake-pizza", orderId, bakeDuration);
                successHandler.execute("deliver-pizza", orderId);
            });
        });
    }

}
