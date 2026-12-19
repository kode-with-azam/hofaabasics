package com.hofaabasics.insights.audit.domain.port.out;

import com.hofaabasics.insights.audit.domain.AuditEntry;
import java.time.Instant;
import java.util.List;

/** Logins and role changes from the identity provider, already translated into audit entries. */
public interface IdentityEvents {
    boolean configured();                       // false: no credentials, the import is off
    List<AuditEntry> since(Instant from);
}