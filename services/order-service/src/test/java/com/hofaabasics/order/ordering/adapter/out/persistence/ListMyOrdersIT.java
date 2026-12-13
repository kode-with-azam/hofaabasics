package com.hofaabasics.order.ordering.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.Order;
import com.hofaabasics.order.ordering.domain.OrderLine;
import com.hofaabasics.order.ordering.domain.OrderSummary;
import com.hofaabasics.order.ordering.domain.port.out.OrderRepository;
import com.hofaabasics.platform.money.Money;
import com.hofaabasics.platform.web.InvalidCursor;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = "ORDERS_DB_PASSWORD=not-used-in-tests")
@Testcontainers
class ListMyOrdersIT {

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"));

    @Autowired OrderRepository orders;

    private Order placeFor(CustomerId customer) {
        var order = Order.place(customer, List.of(new OrderLine("SKU-1", 1, Money.ofCents(1500))));
        orders.save(order);
        return order;
    }

    @Test
    void pagesThroughOneCustomersOrdersNewestFirst() {
        var alice = new CustomerId("alice-" + UUID.randomUUID());   // unique per run: no clean-up needed
        var first = placeFor(alice);
        var second = placeFor(alice);
        var third = placeFor(alice);

        var page1 = orders.findByCustomer(alice, null, 2);
        assertThat(page1.items()).extracting(OrderSummary::id).containsExactly(third.id(), second.id());
        assertThat(page1.nextCursor()).isNotNull();

        var page2 = orders.findByCustomer(alice, page1.nextCursor(), 2);
        assertThat(page2.items()).extracting(OrderSummary::id).containsExactly(first.id());
        assertThat(page2.nextCursor()).isNull();                     // last page
    }

    @Test
    void neverReturnsAnotherCustomersOrders() {
        var alice = new CustomerId("alice-" + UUID.randomUUID());
        var bob = new CustomerId("bob-" + UUID.randomUUID());
        placeFor(bob);

        assertThat(orders.findByCustomer(alice, null, 20).items()).isEmpty();
    }

    @Test
    void aTamperedCursorIsRejectedCleanly() {
        var alice = new CustomerId("alice-" + UUID.randomUUID());
        assertThatThrownBy(() -> orders.findByCustomer(alice, "not-a-real-cursor!", 20))
                .isInstanceOf(InvalidCursor.class);                  // the handler turns this into 400 INVALID_CURSOR
    }
}