package com.hofaabasics.insights.audit.application;

import com.hofaabasics.insights.audit.domain.port.in.MaintainAuditPartitionsUseCase;
import com.hofaabasics.insights.audit.domain.port.out.AuditPartitions;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
class AuditPartitionService implements MaintainAuditPartitionsUseCase {

    private static final int MONTHS_AHEAD = 3;

    private final AuditPartitions partitions;
    private final int retentionYears;

    AuditPartitionService(AuditPartitions partitions, @Value("${hofaa.audit.retention-years:7}") int retentionYears) {
        this.partitions = partitions;
        this.retentionYears = retentionYears;
    }

    @Override
    public PartitionResult maintain(YearMonth current) {
        TreeSet<YearMonth> existing = new TreeSet<>(partitions.existing());           // oldest first
        int created = 0;
        for (int i = 0; i <= MONTHS_AHEAD; i++) {
            YearMonth month = current.plusMonths(i);
            if (existing.add(month)) {
                partitions.create(month);
                created++;
            }
        }
        YearMonth oldestKept = current.minusYears(retentionYears);
        List<YearMonth> dropped = new ArrayList<>(), kept = new ArrayList<>();
        for (YearMonth month : existing) {
            if (!month.isBefore(oldestKept)) break;                                   // the rest are younger
            if (partitions.fullyVerified(month)) {
                partitions.drop(month);
                dropped.add(month);
            } else {
                kept.add(month);                                                      // never drop what was not verified
            }
        }
        return new PartitionResult(created, dropped, kept);
    }
}