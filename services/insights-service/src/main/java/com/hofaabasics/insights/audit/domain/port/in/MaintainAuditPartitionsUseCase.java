package com.hofaabasics.insights.audit.domain.port.in;

import java.time.YearMonth;
import java.util.List;

public interface MaintainAuditPartitionsUseCase {

    PartitionResult maintain(YearMonth current);

    record PartitionResult(int created, List<YearMonth> dropped, List<YearMonth> keptUnverified) {}
}