package com.hofaabasics.order.ordering.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.Order;
import com.hofaabasics.order.ordering.domain.OrderId;
import com.hofaabasics.order.ordering.domain.OrderNotFound;
import com.hofaabasics.order.ordering.domain.port.out.OrderRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GetMyOrderServiceTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final GetMyOrderService service = new GetMyOrderService(orders);
    private final CustomerId alice = new CustomerId("alice-sub");
    private final OrderId id = new OrderId(UUID.randomUUID());

    @Test
    void theOwnerGetsTheirOrder() {
        Order order = mock(Order.class);
        when(order.customerId()).thenReturn(alice);
        when(orders.findById(id)).thenReturn(Optional.of(order));

        assertThat(service.get(alice, id)).isSameAs(order);
    }

    @Test
    void someoneElsesOrderIsNotFound() {
        Order order = mock(Order.class);
        when(order.customerId()).thenReturn(new CustomerId("bob-sub"));
        when(orders.findById(id)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.get(alice, id)).isInstanceOf(OrderNotFound.class);
    }

    @Test
    void aMissingOrderIsNotFound() {
        when(orders.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(alice, id)).isInstanceOf(OrderNotFound.class);
    }
}