package com.hofaabasics.order.ordering.domain;

import com.hofaabasics.platform.money.Money;
import java.util.List;
import java.util.Objects;

public final class Order {
    private final OrderId id;
    private final CustomerId customerId;
    private final List<OrderLine> lines;
    private OrderStatus status;
    private String cancelReason;

    private Order(OrderId id, CustomerId customerId, List<OrderLine> lines, OrderStatus status, String cancelReason) {
        this.id = Objects.requireNonNull(id);
        this.customerId = Objects.requireNonNull(customerId);
        this.lines = List.copyOf(lines);
        this.status = Objects.requireNonNull(status);
        this.cancelReason = cancelReason;
    }

    public static Order place(CustomerId customer, List<OrderLine> lines) {
        Objects.requireNonNull(customer, "customer");
        if (lines == null || lines.isEmpty()) throw new IllegalArgumentException("Order needs at least one line");
        return new Order(OrderId.newId(), customer, lines, OrderStatus.PENDING, null);
    }

    /** Rebuilds a stored order (persistence adapter, Phase 2). Applies no business rules. */
    public static Order restore(OrderId id, CustomerId customer, List<OrderLine> lines, OrderStatus status, String cancelReason) {
        return new Order(id, customer, lines, status, cancelReason);
    }

    public void confirm() { moveTo(OrderStatus.CONFIRMED); }

    public void cancel(String reason) {
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("A cancel needs a reason");
        moveTo(OrderStatus.CANCELLED);
        this.cancelReason = reason;
    }

    public Money total() {
        return lines.stream().map(OrderLine::subtotal).reduce(Money.ZERO, Money::add);
    }

    private void moveTo(OrderStatus next) {
        if (!status.canMoveTo(next)) {
            throw new IllegalStateException("Order " + id.value() + " cannot go from " + status + " to " + next);
        }
        status = next;
    }

    public OrderId id() { return id; }
    public CustomerId customerId() { return customerId; }
    public List<OrderLine> lines() { return lines; }
    public OrderStatus status() { return status; }
    public String cancelReason() { return cancelReason; }
}