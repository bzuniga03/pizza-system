package org.example.pizzasystem.service;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.littlehorse.sdk.common.LHLibUtil;
import io.littlehorse.sdk.common.proto.LittleHorseGrpc.LittleHorseBlockingStub;
import io.littlehorse.sdk.common.proto.RunWfRequest;
import io.littlehorse.sdk.common.proto.WfRun;
import jakarta.transaction.Transactional;
import org.example.pizzasystem.domain.Order;
import org.example.pizzasystem.domain.OrderStatus;
import org.example.pizzasystem.dto.CreateOrderRequest;
import org.example.pizzasystem.dto.OrderResponse;
import org.example.pizzasystem.exception.OrderAlreadyExistsException;
import org.example.pizzasystem.exception.OrderNotFoundException;
import org.example.pizzasystem.exception.WorkflowServiceException;
import org.example.pizzasystem.repository.OrderRepository;
import org.example.pizzasystem.workflow.PizzaOrderWorkflow;
import org.springframework.stereotype.Service;

import java.util.List;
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

    public OrderResponse createOrder(CreateOrderRequest request) {
        String orderIdStr = request.orderId().toString();
        RunWfRequest wfRequest = RunWfRequest.newBuilder()
                .setWfSpecName(PizzaOrderWorkflow.WF_SPEC_NAME)
                .setId(orderIdStr)
                .putVariables("order-id", LHLibUtil.objToVarVal(orderIdStr))
                .putVariables("pizza-type", LHLibUtil.objToVarVal(request.pizzaType().name()))
                .putVariables("size", LHLibUtil.objToVarVal(request.size().name()))
                .build();

        try {
            WfRun wfRun = littleHorseBlockingStub.runWf(wfRequest);
            String wfRunId = wfRun.getId().getId();
            return OrderResponse.from(request, wfRunId);
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.ALREADY_EXISTS) {
                throw new OrderAlreadyExistsException(orderIdStr);
            }
            String description = e.getStatus().getDescription();
            throw new WorkflowServiceException(
                    "Workflow service error: " + (description != null ? description : e.getStatus().getCode()),
                    e);
        }
    }

    @Transactional
    public void saveOrder(Order order) {
        orderRepository.save(order);
    }

    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAll().stream()
                .map(OrderResponse::from)
                .toList();
    }

    public OrderResponse getOrderById(UUID id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id.toString()));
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
