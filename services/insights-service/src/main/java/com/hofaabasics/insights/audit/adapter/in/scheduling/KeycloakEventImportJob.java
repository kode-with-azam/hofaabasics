package com.hofaabasics.insights.audit.adapter.in.scheduling;

import com.hofaabasics.insights.audit.domain.port.in.ImportIdentityEventsUseCase;
import com.hofaabasics.insights.audit.domain.port.in.ImportIdentityEventsUseCase.ImportResult;
import com.hofaabasics.insights.audit.domain.port.out.IdentityEvents;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Step 6.11d: every minute, Keycloak's new logins and role changes join the audit trail. One instance at a time. */
@Component
public class KeycloakEventImportJob {

    private static final Logger log = LoggerFactory.getLogger(KeycloakEventImportJob.class);

    private final ImportIdentityEventsUseCase importer;
    private final IdentityEvents source;

    KeycloakEventImportJob(ImportIdentityEventsUseCase importer, IdentityEvents source) {
        this.importer = importer;
        this.source = source;
        if (!source.configured()) log.info("Keycloak event import is off: no client secret (normal in tests and CI)");
    }

    @Scheduled(fixedDelayString = "${hofaa.keycloak-events.interval:60s}", initialDelayString = "PT20S")
    @SchedulerLock(name = "keycloakEventImport", lockAtMostFor = "PT10M")
    public void run() {
        if (!source.configured()) return;
        try {
            ImportResult result = importer.importNew();
            if (result.appended() > 0) {
                log.info("Imported {} Keycloak event(s) into the audit trail ({} read)", result.appended(), result.fetched());
            }
        } catch (RuntimeException e) {                           // Keycloak down: try again next minute, from the same checkpoint
            log.warn("Keycloak event import failed, will retry: {}", e.toString());
        }
    }
}