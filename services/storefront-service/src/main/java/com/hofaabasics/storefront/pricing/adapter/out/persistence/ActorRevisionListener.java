package com.hofaabasics.storefront.pricing.adapter.out.persistence;

import com.hofaabasics.platform.tenant.TenantContext;
import org.hibernate.envers.RevisionListener;
import org.springframework.data.domain.AuditorAware;

/** Fills each revision with the same actor the auditing columns use. */
public class ActorRevisionListener implements RevisionListener {

    private final AuditorAware<String> auditor;

    // Hibernate creates this class through Spring (Boot wires Hibernate to the Spring bean factory),
    // so the platform's 'auditor' bean is injected here
    public ActorRevisionListener(AuditorAware<String> auditor) { this.auditor = auditor; }

    @Override
    public void newRevision(Object revisionEntity) {
        var revision = (RevisionInfo) revisionEntity;
        revision.setActor(auditor.getCurrentAuditor().orElse("system:unknown"));
        revision.setTenantId(TenantContext.current());
    }
}