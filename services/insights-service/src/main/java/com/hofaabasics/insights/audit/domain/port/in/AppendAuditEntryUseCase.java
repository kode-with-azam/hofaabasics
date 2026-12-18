package com.hofaabasics.insights.audit.domain.port.in;

import com.hofaabasics.insights.audit.domain.AuditEntry;

public interface AppendAuditEntryUseCase {
    /** True if appended; false if this entry (same id) was already stored. */
    boolean append(AuditEntry entry);
}