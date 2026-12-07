package com.hofaabasics.order.ordering.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hofaabasics.platform.money.Money;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderTest {
    private final CustomerId alice = new CustomerId("alice-sub");
    private final List<OrderLine> twoLines = List.of(
            new OrderLine("LAP-001", 2, Money.ofCents(129_900)),
            new OrderLine("MOU-002", 1, Money.ofCents(2_500)));

    @Test void placeStartsPendingAndTotalsTheLines() {
        Order order = Order.place(alice, twoLines);
        assertThat(order.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.total()).isEqualTo(Money.ofCents(262_300));
    }

    @Test void placeRefusesAnEmptyOrder() {
        assertThatThrownBy(() -> Order.place(alice, List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test void linesCannotBeChangedFromOutside() {
        Order order = Order.place(alice, twoLines);
        assertThatThrownBy(() -> order.lines().add(twoLines.get(0))).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test void confirmMovesPendingToConfirmed() {
        Order order = Order.place(alice, twoLines);
        order.confirm();
        assertThat(order.status()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test void confirmTwiceIsRefused() {
        Order order = Order.place(alice, twoLines);
        order.confirm();
        assertThatThrownBy(order::confirm).isInstanceOf(IllegalStateException.class);
    }

    @Test void cancelKeepsTheReason() {
        Order order = Order.place(alice, twoLines);
        order.cancel("out of stock");
        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.cancelReason()).isEqualTo("out of stock");
    }

    @Test void aCancelledOrderCannotBeConfirmed() {
        Order order = Order.place(alice, twoLines);
        order.cancel("payment failed");
        assertThatThrownBy(order::confirm).isInstanceOf(IllegalStateException.class);
    }

    @Test void cancelNeedsAReason() {
        Order order = Order.place(alice, twoLines);
        assertThatThrownBy(() -> order.cancel(" ")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test void aLineNeedsAPositiveQuantity() {
        assertThatThrownBy(() -> new OrderLine("LAP-001", 0, Money.ofCents(100))).isInstanceOf(IllegalArgumentException.class);
    }
}