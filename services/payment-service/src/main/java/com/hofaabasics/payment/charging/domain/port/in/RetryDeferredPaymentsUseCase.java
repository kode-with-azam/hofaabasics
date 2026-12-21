package com.hofaabasics.payment.charging.domain.port.in;

/** Step 7.7a: charge the payments that are due again. Returns how many were tried (Integer: ShedLock returns null when it skips a run). */
public interface RetryDeferredPaymentsUseCase {
    Integer retryDue(int limit);
}