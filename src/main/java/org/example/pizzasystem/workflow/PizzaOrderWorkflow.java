package org.example.pizzasystem.workflow;

import io.littlehorse.sdk.wfsdk.WfRunVariable;
import io.littlehorse.sdk.wfsdk.Workflow;
import io.littlehorse.sdk.wfsdk.WorkflowThread;

public class PizzaOrderWorkflow {

    public static final String WF_SPEC_NAME = "pizza-order";

    public static Workflow getWorkflow() {
        return Workflow.newWorkflow(WF_SPEC_NAME, PizzaOrderWorkflow::wfLogic);
    }

    static void wfLogic(WorkflowThread wf) {
        WfRunVariable orderId = wf.declareStr("order-id").required().searchable();
        WfRunVariable pizzaType = wf.declareStr("pizza-type").required();
        WfRunVariable size = wf.declareStr("size").required();

        wf.execute("create-order", orderId, pizzaType, size);
        wf.execute("confirm-payment", orderId);
        wf.execute("prepare-pizza", orderId);
        wf.execute("bake-pizza", orderId);
        wf.execute("deliver-pizza", orderId);
    }

}
