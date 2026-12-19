package com.hofaabasics.insights.audit.application;

import com.hofaabasics.insights.audit.domain.AuditEntry;
import com.hofaabasics.insights.audit.domain.port.in.AppendAuditEntryUseCase;
import com.hofaabasics.insights.audit.domain.port.in.ImportIdentityEventsUseCase;
import com.hofaabasics.insights.audit.domain.port.out.IdentityEvents;
import com.hofaabasics.insights.audit.domain.port.out.ImportCheckpoints;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
class IdentityEventImporter implements ImportIdentityEventsUseCase {

    static final String SOURCE = "keycloak";
    private static final Duration OVERLAP = Duration.ofMinutes(5);       // re-read a little: events can be saved late
    private static final Duration FIRST_RUN = Duration.ofDays(30);       // everything Keycloak keeps

    private final IdentityEvents events;
    private final ImportCheckpoints checkpoints;
    private final AppendAuditEntryUseCase append;

    IdentityEventImporter(IdentityEvents events, ImportCheckpoints checkpoints, AppendAuditEntryUseCase append) {
        this.events = events;
        this.checkpoints = checkpoints;
        this.append = append;
    }

    @Override
    public ImportResult importNew() {
        Instant from = checkpoints.readUntil(SOURCE).map(t -> t.minus(OVERLAP)).orElse(Instant.now().minus(FIRST_RUN));
        List<AuditEntry> fetched = new ArrayList<>(events.since(from));
        fetched.sort(Comparator.comparing(AuditEntry::occurredAt));      // append in the order they happened
        int appended = 0;
        for (AuditEntry entry : fetched) {
            if (append.append(entry)) appended++;                        // own transaction each; a re-read one changes nothing
        }
        fetched.stream().map(AuditEntry::occurredAt).max(Comparator.naturalOrder())
                .ifPresent(last -> checkpoints.save(SOURCE, last));      // only after the entries are stored
        return new ImportResult(fetched.size(), appended);
    }
}