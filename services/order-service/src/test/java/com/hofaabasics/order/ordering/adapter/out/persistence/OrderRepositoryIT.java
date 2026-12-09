package com.hofaabasics.order.ordering.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.order.ordering.domain.*;
import com.hofaabasics.order.ordering.domain.port.out.OrderRepository;
import com.hofaabasics.platform.money.Money;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

// The password placeholder in application.yml must resolve; @ServiceConnection supplies the real connection.
@SpringBootTest(properties = "ORDERS_DB_PASSWORD=not-used-in-tests")
@Testcontainers
class OrderRepositoryIT {

    @Container @ServiceConnection
    static PostgreSQLContainer pg = new PostgreSQLContainer("postgres:18");

    @Autowired OrderRepository repo;   // the port; Spring injects our adapter
    @Autowired JdbcTemplate jdbc;

    private Order newOrder() {
        return Order.place(new CustomerId("alice-sub"), List.of(
                new OrderLine("LAP-001", 2, Money.ofCents(129_900)),
                new OrderLine("MOU-002", 1, Money.ofCents(2_500))));
    }

    @Test void savesAndLoadsAnOrder() {
        Order order = newOrder();
        repo.save(order);

        Order loaded = repo.findById(order.id()).orElseThrow();
        assertThat(loaded.total()).isEqualTo(Money.ofCents(262_300));
        assertThat(loaded.lines()).hasSize(2);
        assertThat(loaded.status()).isEqualTo(OrderStatus.PENDING);
    }

    @Test void savingAgainUpdatesTheRowAndBumpsTheVersion() {
        Order order = newOrder();
        repo.save(order);
        order.cancel("customer changed their mind");
        repo.save(order);

        Order loaded = repo.findById(order.id()).orElseThrow();
        assertThat(loaded.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(loaded.cancelReason()).isEqualTo("customer changed their mind");
        assertThat(jdbc.queryForObject("select version from orders.orders where id = ?", Long.class, order.id().value()))
                .isEqualTo(1L);
    }

    @Test void standardColumnsAreFilledAutomatically() {
        Order order = newOrder();
        repo.save(order);

        Map<String, Object> row = jdbc.queryForMap(
                "select tenant_id, created_by, updated_by, created_at from orders.orders where id = ?", order.id().value());
        assertThat(row).containsEntry("tenant_id", "hofaa")
                .containsEntry("created_by", "system:order-service")
                .containsEntry("updated_by", "system:order-service");
        assertThat(row.get("created_at")).isNotNull();
    }
}