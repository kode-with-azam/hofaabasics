package com.hofaabasics.platform.aop;

import lombok.extern.slf4j.Slf4j;

@Slf4j
class LoggingAuditTrail implements AuditTrail {
    @Override
    public void record(String action, String resourceType, String resourceId) {
        log.info("audit action={} resourceType={} resourceId={}", action, resourceType, resourceId);
    }

    @Override
    public void record(String action, String resourceType, String resourceId, String outcome) {
        log.info("audit action={} resourceType={} resourceId={} outcome={}", action, resourceType, resourceId, outcome);
    }
}