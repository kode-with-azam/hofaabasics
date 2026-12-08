package com.hofaabasics.platform.aop;

/** Where audit entries go. The default logs them; Step 6.11 replaces it with the outbox to insights-service. */
public interface AuditTrail {
    void record(String action, String resourceType, String resourceId);
}