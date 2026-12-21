package com.hofaabasics.payment.charging.adapter.out.persistence;

import com.hofaabasics.payment.charging.domain.port.in.ChargeOrderUseCase.OrderToCharge;
import com.hofaabasics.payment.charging.domain.port.in.GetPaymentUseCase.PaymentView;
import com.hofaabasics.payment.charging.domain.port.out.Payments;
import java.time.Duration;
import java.util.List;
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
    private final Duration stalePending;
    private final int maxAttempts;

    JdbcPayments(JdbcClient jdbc, @Value("${hofaa.tenant.default:hofaa}") String tenantId,
                 @Value("${hofaa.payments.deferred.stale-pending:10m}") Duration stalePending,
                 @Value("${hofaa.payments.deferred.max-attempts:10}") int maxAttempts) {
        this.jdbc = jdbc;
        this.tenantId = tenantId;
        this.stalePending = stalePending;
        this.maxAttempts = maxAttempts;
    }

    @Override
    @Transactional
    public boolean startOrResume(OrderToCharge order) {
        jdbc.sql("""
                INSERT INTO payment.payment (id, tenant_id, order_id, customer_id, currency, amount_cents, status, created_by, updated_by)
                VALUES (:id, :tenant, :order, :customer, :currency, :amount, 'PENDING', :by, :by)
                ON CONFLICT (order_id) DO NOTHING
                """)
            .param("id", UUID.randomUUID()).param("tenant", tenantId).param("order", order.orderId())
            .param("customer", order.customerId()).param("currency", order.currency())
            .param("amount", order.amountCents()).param("by", WRITER)
            .update();
        String status = jdbc.sql("SELECT status FROM payment.payment WHERE order_id = :order")
                .param("order", order.orderId()).query(String.class).single();
        return "PENDING".equals(status);
    }

    @Override
    @Transactional
    public void finish(UUID orderId, String status, String providerRef) {
        jdbc.sql("""
                UPDATE payment.payment SET status = :status, provider_ref = :ref, next_attempt_at = NULL,
                                           version = version + 1, updated_at = now(), updated_by = :by
                WHERE order_id = :order AND status IN ('PENDING', 'DEFERRED')
                """)
            .param("status", status).param("ref", providerRef).param("by", WRITER).param("order", orderId)
            .update();
    }

    /** Step 7.7a: back-off from the attempts before this one: 1, 2, 4, 8, 16, then every 30 minutes. */
    @Override
    @Transactional
    public int defer(UUID orderId, String reason) {
        String error = reason == null ? null : reason.length() > 300 ? reason.substring(0, 300) : reason;
        return jdbc.sql("""
                UPDATE payment.payment
                   SET status = 'DEFERRED', attempts = attempts + 1, last_error = :error,
                       next_attempt_at = now() + make_interval(mins => LEAST(power(2, attempts)::int, 30)),
                       version = version + 1, updated_at = now(), updated_by = :by
                 WHERE order_id = :order AND status IN ('PENDING', 'DEFERRED')
                RETURNING attempts
                """)
            .param("error", error).param("by", WRITER).param("order", orderId)
            .query(Integer.class).optional().orElse(0);                    // 0: it was finished meanwhile
    }

    /** Step 7.7a: due rows, oldest first. The claim itself is the lease: next_attempt_at moves 5 minutes out. */
    @Override
    @Transactional
    public List<DuePayment> claimDue(int limit) {
        return jdbc.sql("""
                UPDATE payment.payment
                   SET status = 'DEFERRED', next_attempt_at = now() + interval '5 minutes',
                       updated_at = now(), updated_by = :by
                 WHERE id IN (SELECT id FROM payment.payment
                               WHERE attempts < :max
                                 AND ((status = 'DEFERRED' AND next_attempt_at <= now())
                                   OR (status = 'PENDING'  AND updated_at < now() - make_interval(secs => :staleSeconds)))
                               ORDER BY COALESCE(next_attempt_at, updated_at)
                               LIMIT :limit
                               FOR UPDATE SKIP LOCKED)
                RETURNING order_id, customer_id, currency, amount_cents, attempts
                """)
            .param("by", WRITER).param("max", maxAttempts).param("staleSeconds", stalePending.toSeconds()).param("limit", limit)
            .query((rs, n) -> new DuePayment(
                    new OrderToCharge(rs.getObject("order_id", UUID.class), rs.getString("customer_id"),
                            rs.getString("currency"), rs.getLong("amount_cents")),
                    rs.getInt("attempts")))
            .list();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PaymentView> forCustomer(UUID orderId, String customerId) {
        return jdbc.sql("""
                SELECT order_id, status, currency, amount_cents, provider_ref FROM payment.payment
                WHERE order_id = :order AND customer_id = :customer
                """)
            .param("order", orderId).param("customer", customerId)
            .query((rs, n) -> new PaymentView(rs.getObject("order_id", UUID.class), rs.getString("status"),
                    rs.getString("currency"), rs.getLong("amount_cents"), rs.getString("provider_ref")))
            .optional();
    }
}