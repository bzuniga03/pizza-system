package org.example.pizzasystem.service;

import io.littlehorse.sdk.common.proto.LittleHorseGrpc.LittleHorseBlockingStub;
import io.littlehorse.sdk.common.proto.PutExternalEventRequest;
import io.littlehorse.sdk.common.proto.RunWfRequest;
import io.littlehorse.sdk.common.proto.WfRun;
import io.littlehorse.sdk.common.proto.WfRunId;
import org.example.pizzasystem.domain.Order;
import org.example.pizzasystem.domain.OrderStatus;
import org.example.pizzasystem.domain.PaymentStatus;
import org.example.pizzasystem.domain.PizzaSize;
import org.example.pizzasystem.domain.PizzaType;
import org.example.pizzasystem.dto.CreateOrderRequest;
import org.example.pizzasystem.dto.OrderResponse;
import org.example.pizzasystem.exception.OrderNotFoundException;
import org.example.pizzasystem.exception.PaymentValidationException;
import org.example.pizzasystem.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private LittleHorseBlockingStub littleHorseBlockingStub;

    private OrderService orderService;

    private static final UUID ORDER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String WF_RUN_ID = "wf-run-123";

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, littleHorseBlockingStub);
    }

    @Nested
    @DisplayName("createOrder")
    class CreateOrder {

        @Test
        @DisplayName("returns OrderResponse with wfRunId when workflow starts successfully")
        void success() {
            CreateOrderRequest request = new CreateOrderRequest(ORDER_ID, PizzaType.PEPPERONI, PizzaSize.LARGE);
            WfRun wfRun = WfRun.newBuilder()
                    .setId(WfRunId.newBuilder().setId(WF_RUN_ID).build())
                    .build();

            when(littleHorseBlockingStub.runWf(any(RunWfRequest.class))).thenReturn(wfRun);

            OrderResponse response = orderService.createOrder(request);

            assertThat(response.id()).isEqualTo(ORDER_ID);
            assertThat(response.pizzaType()).isEqualTo(PizzaType.PEPPERONI);
            assertThat(response.size()).isEqualTo(PizzaSize.LARGE);
            assertThat(response.status()).isEqualTo(OrderStatus.CREATED);
            assertThat(response.wfRunId()).isEqualTo(WF_RUN_ID);
            assertThat(response.paid()).isFalse();

            ArgumentCaptor<RunWfRequest> captor = ArgumentCaptor.forClass(RunWfRequest.class);
            verify(littleHorseBlockingStub).runWf(captor.capture());
            assertThat(captor.getValue().getId()).isEqualTo(ORDER_ID.toString());
            assertThat(captor.getValue().getWfSpecName()).isEqualTo("pizza-order");
        }

        @Test
        @DisplayName("throws WorkflowServiceException when workflow call fails")
        void workflowCallFails() {
            CreateOrderRequest request = new CreateOrderRequest(ORDER_ID, PizzaType.MARGARITA, PizzaSize.MEDIUM);
            RuntimeException error = new RuntimeException("Workflow failed");

            when(littleHorseBlockingStub.runWf(any(RunWfRequest.class))).thenThrow(error);

            assertThatThrownBy(() -> orderService.createOrder(request))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageContaining("Workflow failed");
        }
    }

    @Nested
    @DisplayName("getOrderById")
    class GetOrderById {

        @Test
        @DisplayName("returns OrderResponse when order exists")
        void found() {
            Order order = order(ORDER_ID, "run-1");
            when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

            OrderResponse response = orderService.getOrderById(ORDER_ID);

            assertThat(response.id()).isEqualTo(ORDER_ID);
            assertThat(response.wfRunId()).isEqualTo("run-1");
        }

        @Test
        @DisplayName("throws OrderNotFoundException when order does not exist")
        void notFound() {
            when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderService.getOrderById(ORDER_ID))
                    .isInstanceOf(OrderNotFoundException.class)
                    .hasMessageContaining(ORDER_ID.toString());
        }
    }

    @Nested
    @DisplayName("getAllOrders")
    class GetAllOrders {

        @Test
        @DisplayName("returns list of OrderResponse from repository")
        void success() {
            Order order1 = order(ORDER_ID, "run-1");
            Order order2 = order(UUID.fromString("22222222-2222-2222-2222-222222222222"), "run-2");
            when(orderRepository.findAll()).thenReturn(List.of(order1, order2));

            List<OrderResponse> responses = orderService.getAllOrders();

            assertThat(responses).hasSize(2);
            assertThat(responses.get(0).id()).isEqualTo(ORDER_ID);
            assertThat(responses.get(1).id()).isEqualTo(UUID.fromString("22222222-2222-2222-2222-222222222222"));
        }

        @Test
        @DisplayName("returns empty list when no orders")
        void empty() {
            when(orderRepository.findAll()).thenReturn(List.of());

            List<OrderResponse> responses = orderService.getAllOrders();

            assertThat(responses).isEmpty();
        }
    }

    @Nested
    @DisplayName("saveOrder")
    class SaveOrder {

        @Test
        @DisplayName("delegates to repository save")
        void success() {
            Order order = order(ORDER_ID, "run-1");

            orderService.saveOrder(order);

            verify(orderRepository).save(order);
        }
    }

    @Nested
    @DisplayName("updateOrderStatus")
    class UpdateOrderStatus {

        @Test
        @DisplayName("updates and saves order when found")
        void success() {
            Order order = order(ORDER_ID, "run-1");
            when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

            orderService.updateOrderStatus(ORDER_ID.toString(), OrderStatus.PREPARING);

            assertThat(order.getStatus()).isEqualTo(OrderStatus.PREPARING);
            verify(orderRepository).save(order);
        }

        @Test
        @DisplayName("does nothing when order not found")
        void notFound() {
            when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

            orderService.updateOrderStatus(ORDER_ID.toString(), OrderStatus.CANCELLED);

            verify(orderRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("validatePayment")
    class ValidatePayment {

        @Test
        @DisplayName("puts payment-validated event and returns OrderResponse when SUCCESSFUL")
        void successful() {
            Order order = order(ORDER_ID, "run-1");
            when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

            OrderResponse response = orderService.validatePayment(ORDER_ID, PaymentStatus.SUCCESSFUL);

            assertThat(response.id()).isEqualTo(ORDER_ID);
            verify(littleHorseBlockingStub).putExternalEvent(any(PutExternalEventRequest.class));
        }

        @Test
        @DisplayName("puts payment-canceled then payment-validated when CANCELED")
        void canceled() {
            Order order = order(ORDER_ID, "run-1");
            when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

            orderService.validatePayment(ORDER_ID, PaymentStatus.CANCELED);

            verify(littleHorseBlockingStub, times(2)).putExternalEvent(any(PutExternalEventRequest.class));
        }

        @Test
        @DisplayName("throws OrderNotFoundException when order does not exist")
        void orderNotFound() {
            when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderService.validatePayment(ORDER_ID, PaymentStatus.SUCCESSFUL))
                    .isInstanceOf(OrderNotFoundException.class);
        }

        @Test
        @DisplayName("throws PaymentValidationException when order already paid")
        void alreadyPaid() {
            Order order = order(ORDER_ID, "run-1");
            order.setPaid(true);
            when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

            assertThatThrownBy(() -> orderService.validatePayment(ORDER_ID, PaymentStatus.SUCCESSFUL))
                    .isInstanceOf(PaymentValidationException.class)
                    .hasMessageContaining("Payment already validated");
        }

        @Test
        @DisplayName("throws PaymentValidationException when order status is not CREATED")
        void wrongStatus() {
            Order order = order(ORDER_ID, "run-1");
            order.setStatus(OrderStatus.PREPARING);
            when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

            assertThatThrownBy(() -> orderService.validatePayment(ORDER_ID, PaymentStatus.SUCCESSFUL))
                    .isInstanceOf(PaymentValidationException.class)
                    .hasMessageContaining("Cannot validate payment");
        }
    }

    @Nested
    @DisplayName("markOrderPaid")
    class MarkOrderPaid {

        @Test
        @DisplayName("sets paid and PAYMENT_CONFIRMED when order exists")
        void success() {
            Order order = order(ORDER_ID, "run-1");
            when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

            orderService.markOrderPaid(ORDER_ID.toString());

            assertThat(order.isPaid()).isTrue();
            assertThat(order.getStatus()).isEqualTo(OrderStatus.PAYMENT_CONFIRMED);
            verify(orderRepository).save(order);
        }

        @Test
        @DisplayName("does nothing when order not found")
        void notFound() {
            when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

            orderService.markOrderPaid(ORDER_ID.toString());

            verify(orderRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("cancelOrder")
    class CancelOrder {

        @Test
        @DisplayName("updates order status to CANCELLED")
        void success() {
            Order order = order(ORDER_ID, "run-1");
            when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

            orderService.cancelOrder(ORDER_ID.toString());

            assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
            verify(orderRepository).save(order);
        }
    }

    private static Order order(UUID id, String wfRunId) {
        Order order = new Order();
        order.setId(id);
        order.setPizzaType(PizzaType.PEPPERONI);
        order.setSize(PizzaSize.MEDIUM);
        order.setStatus(OrderStatus.CREATED);
        order.setPaid(false);
        order.setWfRunId(wfRunId);
        order.setCreatedAt(Instant.now());
        return order;
    }
}
