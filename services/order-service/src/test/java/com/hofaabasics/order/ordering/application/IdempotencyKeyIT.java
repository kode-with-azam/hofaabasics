package com.hofaabasics.order.ordering.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hofaabasics.order.TestcontainersConfiguration;
import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.IdempotencyKeyReused;
import com.hofaabasics.order.ordering.domain.UnknownProduct;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderCommand;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderOnceUseCase;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderOnceUseCase.Placed;
import com.hofaabasics.order.ordering.domain.port.out.OrderRepository;
import com.hofaabasics.order.ordering.domain.port.out.PriceLookup;
import com.hofaabasics.platform.money.Money;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

@SpringBootTest(properties = "ORDERS_DB_PASSWORD=not-used-in-tests")
@Import({TestcontainersConfiguration.class, IdempotencyKeyIT.Prices.class})
class IdempotencyKeyIT {

    @TestConfiguration
    static class Prices {
        @Bean @Primary
        PriceLookup prices() {                     // every SKU costs $10.00, except NOPE-001, which does not exist
            return skus -> skus.stream().filter(s -> !s.equals("NOPE-001"))
                    .collect(Collectors.toMap(s -> s, s -> Money.ofCents(1000)));
        }
    }

    @Autowired PlaceOrderOnceUseCase placeOrder;
    @Autowired OrderRepository orders;

    private final CustomerId alice = new CustomerId("alice-" + UUID.randomUUID());
    private final String key = UUID.randomUUID().toString();

    @Test
    void theSameKeyAndBodyTwiceCreateOneOrder() {
        Placed first = placeOrder.place(cmd(alice, Map.of("LAP-001", 1)), key);
        Placed retry = placeOrder.place(cmd(alice, Map.of("LAP-001", 1)), key);

        assertThat(retry.orderId()).isEqualTo(first.orderId());
        assertThat(first.replayed()).isFalse();
        assertThat(retry.replayed()).isTrue();
        assertThat(ordersOf(alice)).isEqualTo(1);
    }

    @Test
    void theSameKeyWithADifferentBodyIsRefused() {
        placeOrder.place(cmd(alice, Map.of("LAP-001", 1)), key);

        assertThatThrownBy(() -> placeOrder.place(cmd(alice, Map.of("LAP-001", 2)), key))
                .isInstanceOf(IdempotencyKeyReused.class);
        assertThat(ordersOf(alice)).isEqualTo(1);
    }

    @Test
    void keysBelongToTheirCustomer() {
        CustomerId bob = new CustomerId("bob-" + UUID.randomUUID());
        Placed a = placeOrder.place(cmd(alice, Map.of("LAP-001", 1)), key);
        Placed b = placeOrder.place(cmd(bob, Map.of("LAP-001", 1)), key);      // same key, different customer

        assertThat(b.orderId()).isNotEqualTo(a.orderId());
        assertThat(b.replayed()).isFalse();
    }

    @Test
    void aFailedRequestDoesNotUseUpItsKey() {
        assertThatThrownBy(() -> placeOrder.place(cmd(alice, Map.of("NOPE-001", 1)), key))
                .isInstanceOf(UnknownProduct.class);                             // rolled back, key row included

        Placed fixed = placeOrder.place(cmd(alice, Map.of("LAP-001", 1)), key);  // same key, corrected cart
        assertThat(fixed.replayed()).isFalse();
        assertThat(ordersOf(alice)).isEqualTo(1);
    }

    @Test
    void aDoubleClickCreatesOneOrder() throws Exception {
        var start = new CountDownLatch(1);
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Placed>> clicks = List.of(
                    pool.submit(() -> { start.await(); return placeOrder.place(cmd(alice, Map.of("LAP-001", 1)), key); }),
                    pool.submit(() -> { start.await(); return placeOrder.place(cmd(alice, Map.of("LAP-001", 1)), key); }));
            start.countDown();                                                   // both requests at the same moment

            assertThat(clicks.get(0).get().orderId()).isEqualTo(clicks.get(1).get().orderId());
        }
        assertThat(ordersOf(alice)).isEqualTo(1);
    }

    private static PlaceOrderCommand cmd(CustomerId customer, Map<String, Integer> lines) {
        return new PlaceOrderCommand(customer, lines);
    }

    private int ordersOf(CustomerId customer) {
        return orders.findByCustomer(customer, null, 10).items().size();
    }
}