package com.hofaabasics.insights.audit.adapter.in.scheduling;

import com.hofaabasics.insights.audit.domain.port.in.VerifyAuditChainUseCase;
import com.hofaabasics.insights.audit.domain.port.in.VerifyAuditChainUseCase.ChainCheck;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Step 6.11d: every night, recompute every shop's chain. A broken chain is an incident: log it and count it, never repair it. */
@Component
public class AuditChainCheckJob {

    private static final Logger log = LoggerFactory.getLogger(AuditChainCheckJob.class);

    private final VerifyAuditChainUseCase verify;
    private final Counter brokenChains;

    AuditChainCheckJob(VerifyAuditChainUseCase verify, MeterRegistry meters) {
        this.verify = verify;
        this.brokenChains = Counter.builder("audit.chain.broken")
                .description("Shops whose audit chain failed the nightly check")       // Phase 12 alerts on any increase
                .register(meters);
    }

    /** Returns null when another instance holds the lock and this run was skipped. */
    @Scheduled(cron = "${hofaa.audit.chain-check-cron:0 23 3 * * *}", zone = "UTC")
    @SchedulerLock(name = "auditChainCheck", lockAtMostFor = "PT2H", lockAtLeastFor = "PT5M")
    public ChainCheck check() {
        ChainCheck result = verify.checkAll();
        result.broken().forEach((shop, entry) ->
                log.error("AuditChainBroken: shop {} has a changed, missing or reordered entry at {}", shop, entry));
        brokenChains.increment(result.broken().size());
        log.info("Audit chain check: {} shop(s) checked, {} broken", result.shopsChecked(), result.broken().size());
        return result;
    }
}