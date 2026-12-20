package com.hofaabasics.payment.charging.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hofaabasics.payment.charging.domain.port.in.ChargeOrderUseCase.OrderToCharge;
import com.hofaabasics.payment.charging.domain.port.in.GetPaymentUseCase.PaymentView;
import com.hofaabasics.payment.charging.domain.port.out.PaymentGateway;
import com.hofaabasics.payment.charging.domain.port.out.PaymentGateway.ChargeResult;
import com.hofaabasics.payment.charging.domain.port.out.Payments;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentServiceTest {

    /** In-memory payments: order id -> status. */
    private final Map<UUID, String> status = new HashMap<>();
    private final Payments payments = new Payments() {
        @Override public boolean startOrResume(OrderToCharge o) { return "PENDING".equals(status.computeIfAbsent(o.orderId(), id -> "PENDING")); }
        @Override public void finish(UUID id, String s, String ref) { status.replace(id, "PENDING", s); }
        @Override public Optional<PaymentView> forCustomer(UUID id, String c) { return Optional.empty(); }
    };
    private int calls = 0;
    private final OrderToCharge order = new OrderToCharge(UUID.randomUUID(), "alice-sub", "CAD", 239800);

    @Test
    void aRedeliveredOrderIsChargedOnce() {
        PaymentGateway gateway = (id, cur, cents) -> { calls++; return new ChargeResult("SUCCEEDED", "ch_1"); };
        var service = new PaymentService(payments, gateway);

        service.charge(order);
        service.charge(order);                                         // the same OrderPlaced again

        assertThat(calls).isEqualTo(1);
        assertThat(status).containsEntry(order.orderId(), "SUCCEEDED");
    }

    @Test
    void aFailedChargeStaysPendingAndTheRetryChargesIt() {
        PaymentGateway flaky = (id, cur, cents) -> {
            if (calls++ == 0) throw new IllegalStateException("provider down");
            return new ChargeResult("SUCCEEDED", "ch_2");
        };
        var service = new PaymentService(payments, flaky);

        assertThatThrownBy(() -> service.charge(order)).hasMessage("provider down");
        assertThat(status).containsEntry(order.orderId(), "PENDING");
        service.charge(order);                                         // the platform's retry

        assertThat(status).containsEntry(order.orderId(), "SUCCEEDED");
    }
}