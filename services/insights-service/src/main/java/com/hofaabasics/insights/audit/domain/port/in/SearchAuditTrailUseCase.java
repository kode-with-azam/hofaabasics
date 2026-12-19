package com.hofaabasics.insights.audit.domain.port.in;

import com.hofaabasics.insights.audit.domain.AuditEntry;
import java.time.Instant;
import java.util.List;

public interface SearchAuditTrailUseCase {

    AuditPage search(AuditQuery query);

    /** Every filter is optional. after = the previous page's next cursor. */
    record AuditQuery(String tenantId, String resourceType, String resourceId, String actorId, String action,
                      Instant from, Instant to, String after, int limit) {}

    record AuditPage(List<AuditItem> entries, String next) {}      // next is null on the last page

    record AuditItem(long chainSeq, AuditEntry entry) {}
}