package com.hofaabasics.payment.charging.application;

import com.hofaabasics.payment.charging.domain.port.in.ChargeOrderUseCase;
import com.hofaabasics.payment.charging.domain.port.in.GetPaymentUseCase;
import com.hofaabasics.payment.charging.domain.port.out.PaymentGateway;
import com.hofaabasics.payment.charging.domain.port.out.PaymentGateway.ChargeResult;
import com.hofaabasics.payment.charging.domain.port.out.Payments;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class PaymentService implements ChargeOrderUseCase, GetPaymentUseCase {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final Payments payments;
    private final PaymentGateway gateway;

    PaymentService(Payments payments, PaymentGateway gateway) {
        this.payments = payments;
        this.gateway = gateway;
    }

    /** Deliberately not @Transactional: no database connection is held while the provider answers. */
    @Override
    public void charge(OrderToCharge order) {
        if (!payments.startOrResume(order)) {
            log.info("Payment for order {} already finished; redelivery ignored", order.orderId());
            return;
        }
        ChargeResult result = gateway.charge(order.orderId(), order.currency(), order.amountCents());   // may be slow or fail
        payments.finish(order.orderId(), result.status(), result.providerRef());
        log.info("Payment for order {}: {}", order.orderId(), result.status());
    }

    @Override
    public Optional<PaymentView> forCustomer(UUID orderId, String customerId) {
        return payments.forCustomer(orderId, customerId);
    }
}