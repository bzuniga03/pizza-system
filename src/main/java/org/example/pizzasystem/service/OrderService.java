package org.example.pizzasystem.service;

import io.littlehorse.sdk.common.LHLibUtil;
import io.littlehorse.sdk.common.proto.LittleHorseGrpc.LittleHorseBlockingStub;
import io.littlehorse.sdk.common.proto.RunWfRequest;
import io.littlehorse.sdk.common.proto.WfRun;
import jakarta.transaction.Transactional;
import org.example.pizzasystem.domain.Order;
import org.example.pizzasystem.domain.OrderStatus;
import org.example.pizzasystem.dto.CreateOrderRequest;
import org.example.pizzasystem.dto.OrderResponse;
import org.example.pizzasystem.repository.OrderRepository;
import org.example.pizzasystem.workflow.PizzaOrderWorkflow;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final LittleHorseBlockingStub littleHorseBlockingStub;

    public OrderService(OrderRepository orderRepository,
                        LittleHorseBlockingStub littleHorseBlockingStub) {
        this.orderRepository = orderRepository;
        this.littleHorseBlockingStub = littleHorseBlockingStub;
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {

        Order order = new Order();
        order.setId(request.orderId());
        order.setPizzaType(request.pizzaType());
        order.setSize(request.size());
        order.setStatus(OrderStatus.CREATED);
        order = orderRepository.save(order);

        RunWfRequest wfRequest = RunWfRequest.newBuilder()
                .setWfSpecName(PizzaOrderWorkflow.WF_SPEC_NAME)
                .putVariables("order-id", LHLibUtil.objToVarVal(order.getId().toString()))
                .putVariables("pizza-type", LHLibUtil.objToVarVal(request.pizzaType().name()))
                .putVariables("size", LHLibUtil.objToVarVal(request.size().name()))
                .build();

        WfRun wfRun = littleHorseBlockingStub.runWf(wfRequest);
        String wfRunId = wfRun.getId().getId();
        order.setWfRunId(wfRunId);
        orderRepository.save(order);

        return OrderResponse.from(order);
    }

    @Transactional
    public void updateOrderStatus(String orderId, OrderStatus status) {
        UUID id = UUID.fromString(orderId);
        orderRepository.findById(id).ifPresent(order -> {
            order.setStatus(status);
            orderRepository.save(order);
        });
    }
}
