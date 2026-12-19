package com.hofaabasics.insights.audit.application;

import com.hofaabasics.insights.audit.domain.port.in.SearchAuditTrailUseCase;
import com.hofaabasics.insights.audit.domain.port.out.AuditReader;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AuditSearchService implements SearchAuditTrailUseCase {

    private final AuditReader reader;

    AuditSearchService(AuditReader reader) { this.reader = reader; }

    @Override
    @Transactional(readOnly = true)
    public AuditPage search(AuditQuery q) {
        AuditCursor after = q.after() == null || q.after().isBlank() ? null : AuditCursor.decode(q.after());
        List<AuditItem> rows = reader.find(q, after == null ? null : after.occurredAt(),
                after == null ? null : after.id(), q.limit() + 1);                 // one extra: is there another page?
        boolean more = rows.size() > q.limit();
        List<AuditItem> page = more ? rows.subList(0, q.limit()) : rows;
        String next = more ? new AuditCursor(page.getLast().entry().occurredAt(), page.getLast().entry().id()).encode() : null;
        return new AuditPage(List.copyOf(page), next);
    }
}