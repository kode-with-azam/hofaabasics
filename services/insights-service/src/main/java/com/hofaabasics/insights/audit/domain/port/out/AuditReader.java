package com.hofaabasics.insights.audit.domain.port.out;

import com.hofaabasics.insights.audit.domain.port.in.SearchAuditTrailUseCase.AuditItem;
import com.hofaabasics.insights.audit.domain.port.in.SearchAuditTrailUseCase.AuditQuery;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AuditReader {
    /** Newest first; when beforeAt is given, only entries strictly older than (beforeAt, beforeId). */
    List<AuditItem> find(AuditQuery query, Instant beforeAt, UUID beforeId, int limit);
}