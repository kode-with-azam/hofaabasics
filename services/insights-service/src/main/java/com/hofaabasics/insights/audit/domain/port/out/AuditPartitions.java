package com.hofaabasics.insights.audit.domain.port.out;

import java.time.YearMonth;
import java.util.List;

public interface AuditPartitions {
    List<YearMonth> existing();
    void create(YearMonth month);
    boolean fullyVerified(YearMonth month);     // every entry is at or before its shop's chain checkpoint
    void drop(YearMonth month);
}