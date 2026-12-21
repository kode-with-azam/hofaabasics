package com.hofaabasics.payment.charging.adapter.in.scheduling;

import com.hofaabasics.payment.charging.domain.port.in.RetryDeferredPaymentsUseCase;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Step 7.7a: every minute, one instance (ShedLock) charges the payments that are due again. */
@Component
class DeferredPaymentsJob {

    private final RetryDeferredPaymentsUseCase payments;
    private final int batchSize;

    DeferredPaymentsJob(RetryDeferredPaymentsUseCase payments, @Value("${hofaa.payments.deferred.batch-size:20}") int batchSize) {
        this.payments = payments;
        this.batchSize = batchSize;
    }

    @Scheduled(initialDelayString = "PT30S", fixedDelayString = "PT1M")
    @SchedulerLock(name = "deferred-payments", lockAtMostFor = "PT10M", lockAtLeastFor = "PT30S")
    public Integer run() {
        return payments.retryDue(batchSize);           // the platform's JobMetricsAspect counts these as hofaa_job_items_total
    }
}