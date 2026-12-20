package com.hofaabasics.payment.charging.adapter.in.web;

import com.hofaabasics.payment.charging.domain.port.in.GetPaymentUseCase;
import com.hofaabasics.payment.charging.domain.port.in.GetPaymentUseCase.PaymentView;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PaymentController {

    private final GetPaymentUseCase payments;

    PaymentController(GetPaymentUseCase payments) { this.payments = payments; }

    /** The order page polls this. 404 for someone else's order: it does not even confirm that the order exists. */
    @GetMapping("/api/payments/{orderId}")
    ResponseEntity<PaymentView> get(@PathVariable UUID orderId, @AuthenticationPrincipal Jwt jwt) {
        return payments.forCustomer(orderId, jwt.getSubject())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}