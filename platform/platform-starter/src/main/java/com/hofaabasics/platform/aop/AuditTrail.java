package com.hofaabasics.platform.aop;

/** Where audit entries go. The default logs them; with an outbox they go to insights-service (Step 6.11c). */
public interface AuditTrail {

    /** outcome: SUCCESS, DENIED or FAILED (the audit.events contract). */
    void record(String action, String resourceType, String resourceId, String outcome);

    /** The usual case: the action happened. */
    default void record(String action, String resourceType, String resourceId) {
        record(action, resourceType, resourceId, "SUCCESS");
    }
}