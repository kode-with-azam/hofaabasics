package com.hofaabasics.payment.charging.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.hofaabasics.payment.charging.domain.port.in.ChargeOrderUseCase.OrderToCharge;
import com.hofaabasics.payment.charging.domain.port.in.GetPaymentUseCase.PaymentView;
import com.hofaabasics.payment.charging.domain.port.out.PaymentGateway;
import com.hofaabasics.payment.charging.domain.port.out.PaymentGateway.ChargeResult;
import com.hofaabasics.payment.charging.domain.port.out.Payments;
import com.hofaabasics.payment.charging.domain.port.out.Payments.DuePayment;
import com.hofaabasics.payment.charging.domain.port.out.ProviderUnavailable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentServiceTest {

    /** In-memory payments: order id -> status. */
    private final Map<UUID, String> status = new HashMap<>();
    private final Payments payments = new Payments() {          // a hand-written stand-in for the database
        @Override
        public boolean startOrResume(OrderToCharge o) {
            return "PENDING".equals(status.computeIfAbsent(o.orderId(), id -> "PENDING"));
        }
        @Override
        public void finish(UUID id, String s, String providerRef) {   // "s", not "status": that name is the map above
            status.replace(id, "PENDING", s);
        }
        @Override
        public int defer(UUID id, String reason) {
            return 1;                                               // Step 7.7a: these tests never defer; the Mockito test covers it
        }
        @Override
        public List<DuePayment> claimDue(int limit) {
            return List.of();                                       // Step 7.7a: the retry job is not exercised here
        }
        @Override
        public Optional<PaymentView> forCustomer(UUID id, String customerId) {
            return Optional.empty();
        }
    };
    private int calls = 0;
    private final OrderToCharge order = new OrderToCharge(UUID.randomUUID(), "alice-sub", "CAD", 239800);

    @Test
    void aRedeliveredOrderIsChargedOnce() {
        PaymentGateway gateway = (id, cur, cents) -> { calls++; return new ChargeResult("SUCCEEDED", "ch_1"); };
        var service = new PaymentService(payments, gateway, 10);

        service.charge(order);
        service.charge(order);                                         // the same OrderPlaced again

        assertThat(calls).isEqualTo(1);
        assertThat(status).containsEntry(order.orderId(), "SUCCEEDED");
    }

    @Test
    void aFailedChargeStaysPendingAndTheRetryChargesIt() {
        PaymentGateway flaky = (id, cur, cents) -> {
            if (calls++ == 0) throw new IllegalStateException("provider down");   // not ProviderUnavailable: a surprise, so it propagates
            return new ChargeResult("SUCCEEDED", "ch_2");
        };
        var service = new PaymentService(payments, flaky, 10);

        assertThatThrownBy(() -> service.charge(order)).hasMessage("provider down");
        assertThat(status).containsEntry(order.orderId(), "PENDING");
        service.charge(order);                                         // the platform's retry

        assertThat(status).containsEntry(order.orderId(), "SUCCEEDED");
    }

    @Test
    void anUnreachableProviderDefersThePaymentInsteadOfFailing() {
        Payments payments = mock(Payments.class);
        PaymentGateway gateway = mock(PaymentGateway.class);
        var service = new PaymentService(payments, gateway, 10);
        var order = new OrderToCharge(UUID.randomUUID(), "alice", "CAD", 4999);
        when(payments.startOrResume(order)).thenReturn(true);
        when(gateway.charge(any(), any(), anyLong())).thenThrow(new ProviderUnavailable(new RuntimeException("503 Service Unavailable")));
        when(payments.defer(eq(order.orderId()), anyString())).thenReturn(1);

        service.charge(order);                       // no exception: the Kafka event completes, nothing goes to the DLQ

        verify(payments).defer(eq(order.orderId()), contains("503"));
        verify(payments, never()).finish(any(), any(), any());
    }
}