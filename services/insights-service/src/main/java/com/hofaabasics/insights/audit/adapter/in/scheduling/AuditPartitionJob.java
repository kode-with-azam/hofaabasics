package com.hofaabasics.insights.audit.adapter.in.scheduling;

import com.hofaabasics.insights.audit.domain.port.in.MaintainAuditPartitionsUseCase;
import com.hofaabasics.insights.audit.domain.port.in.MaintainAuditPartitionsUseCase.PartitionResult;
import java.time.YearMonth;
import java.time.ZoneOffset;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Step 6.13: partitions three months ahead; past retention, drop only fully verified months. */
@Component
public class AuditPartitionJob {

    private static final Logger log = LoggerFactory.getLogger(AuditPartitionJob.class);

    private final MaintainAuditPartitionsUseCase partitions;

    AuditPartitionJob(MaintainAuditPartitionsUseCase partitions) { this.partitions = partitions; }

    @Scheduled(cron = "${hofaa.audit.partition-cron:0 40 3 * * *}", zone = "UTC")   // after the 03:23 chain check
    @SchedulerLock(name = "auditPartitions", lockAtMostFor = "PT30M")
    public Integer maintain() {
        PartitionResult result = partitions.maintain(YearMonth.now(ZoneOffset.UTC));
        if (result.created() > 0 || !result.dropped().isEmpty()) {
            log.info("Audit partitions: {} created, dropped {}", result.created(), result.dropped());
        }
        result.keptUnverified().forEach(month -> log.warn(
                "Audit partition {} is past retention but holds entries the chain check has not verified; kept", month));
        return result.created() + result.dropped().size();
    }
}