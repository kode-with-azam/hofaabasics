package com.hofaabasics.order.ordering.application;

import com.hofaabasics.order.ordering.domain.Order;
import com.hofaabasics.order.ordering.domain.OrderId;
import com.hofaabasics.order.ordering.domain.OrderLine;
import com.hofaabasics.order.ordering.domain.OrderPlaced;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderCommand;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderUseCase;
import com.hofaabasics.order.ordering.domain.port.out.EventPublisher;
import com.hofaabasics.order.ordering.domain.port.out.OrderRepository;
import com.hofaabasics.order.ordering.domain.port.out.PriceLookup;
import com.hofaabasics.order.ordering.domain.UnknownProduct;
import com.hofaabasics.platform.money.Money;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;

public class PlaceOrderService implements PlaceOrderUseCase {
    private final OrderRepository orders;
    private final PriceLookup prices;
    private final EventPublisher events;

    public PlaceOrderService(OrderRepository orders, PriceLookup prices, EventPublisher events) {
        this.orders = orders;
        this.prices = prices;
        this.events = events;
    }

    @Override
    @Transactional          // saving the order and recording its event succeed or fail together (the outbox in Phase 6 relies on this)
    public OrderId place(PlaceOrderCommand command) {
        Map<String, Money> current = prices.currentPrices(command.quantitiesBySku().keySet());
        List<OrderLine> lines = command.quantitiesBySku().entrySet().stream()
                .map(e -> {
                    Money price = current.get(e.getKey());
                    if (price == null) throw new UnknownProduct(e.getKey());
                    return new OrderLine(e.getKey(), e.getValue(), price);
                })
                .toList();
        Order order = Order.place(command.customerId(), lines);
        orders.save(order);
        events.publish(new OrderPlaced(order.id(), order.customerId(), order.total(), order.lines()));
        return order.id();
    }
}