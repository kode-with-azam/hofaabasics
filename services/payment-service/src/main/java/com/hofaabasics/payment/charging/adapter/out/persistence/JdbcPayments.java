package com.hofaabasics.payment.charging.adapter.out.persistence;

import com.hofaabasics.payment.charging.domain.port.in.ChargeOrderUseCase.OrderToCharge;
import com.hofaabasics.payment.charging.domain.port.in.GetPaymentUseCase.PaymentView;
import com.hofaabasics.payment.charging.domain.port.out.Payments;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class JdbcPayments implements Payments {

    private static final String WRITER = "payment-service";     // created_by / updated_by for system writes

    private final JdbcClient jdbc;
    private final String tenantId;

    JdbcPayments(JdbcClient jdbc, @Value("${hofaa.tenant.default:hofaa}") String tenantId) {
        this.jdbc = jdbc;
        this.tenantId = tenantId;
    }

    @Override
    @Transactional
    public boolean startOrResume(OrderToCharge order) {
        jdbc.sql("""
                INSERT INTO payment.payment (id, tenant_id, order_id, customer_id, amount_cents, status, created_by, updated_by)
                VALUES (:id, :tenant, :order, :customer, :amount, 'PENDING', :by, :by)
                ON CONFLICT (order_id) DO NOTHING
                """)
            .param("id", UUID.randomUUID()).param("tenant", tenantId).param("order", order.orderId())
            .param("customer", order.customerId()).param("amount", order.amountCents()).param("by", WRITER)
            .update();
        String status = jdbc.sql("SELECT status FROM payment.payment WHERE order_id = :order")
                .param("order", order.orderId()).query(String.class).single();
        return "PENDING".equals(status);
    }

    @Override
    @Transactional
    public void finish(UUID orderId, String status, String providerRef) {
        jdbc.sql("""
                UPDATE payment.payment SET status = :status, provider_ref = :ref, version = version + 1,
                                           updated_at = now(), updated_by = :by
                WHERE order_id = :order AND status = 'PENDING'
                """)
            .param("status", status).param("ref", providerRef).param("by", WRITER).param("order", orderId)
            .update();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PaymentView> forCustomer(UUID orderId, String customerId) {
        return jdbc.sql("""
                SELECT order_id, status, amount_cents, provider_ref FROM payment.payment
                WHERE order_id = :order AND customer_id = :customer
                """)
            .param("order", orderId).param("customer", customerId)
            .query((rs, n) -> new PaymentView(rs.getObject("order_id", UUID.class), rs.getString("status"), "CAD",
                    rs.getLong("amount_cents"), rs.getString("provider_ref")))
            .optional();
    }
}