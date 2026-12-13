package com.hofaabasics.order.ordering.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hofaabasics.order.ordering.domain.*;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderCommand;
import com.hofaabasics.order.ordering.domain.port.out.*;
import com.hofaabasics.platform.money.Money;
import java.util.*;
import org.junit.jupiter.api.Test;

class PlaceOrderServiceTest {
    private final Map<OrderId, Order> saved = new HashMap<>();
    private final List<DomainEvent> published = new ArrayList<>();
    private final OrderRepository repo = new OrderRepository() {
        public void save(Order o) { saved.put(o.id(), o); }
        public Optional<Order> findById(OrderId id) { return Optional.ofNullable(saved.get(id)); }
        @Override
        public OrderSummaryPage findByCustomer(CustomerId customer, String cursor, int size) {
            return new OrderSummaryPage(List.of(), null);   // placing an order never lists orders; an empty page is enough
        }
    };
    private final PriceLookup prices = skus -> Map.of("LAP-001", Money.ofCents(129_900));
    private final PlaceOrderService service = new PlaceOrderService(repo, prices, published::add);

    @Test void placesWithServerSidePricesAndPublishesOrderPlaced() {
        OrderId id = service.place(new PlaceOrderCommand(new CustomerId("alice-sub"), Map.of("LAP-001", 2)));

        assertThat(saved.get(id).total()).isEqualTo(Money.ofCents(259_800));
        assertThat(published).singleElement().isInstanceOf(OrderPlaced.class);
    }

    @Test void refusesAnUnknownProductAndSavesNothing() {
        assertThatThrownBy(() -> service.place(new PlaceOrderCommand(new CustomerId("alice-sub"), Map.of("NOPE-1", 1))))
                .isInstanceOf(UnknownProduct.class);
        assertThat(saved).isEmpty();
        assertThat(published).isEmpty();
    }
}