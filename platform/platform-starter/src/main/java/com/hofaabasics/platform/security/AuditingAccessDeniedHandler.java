package com.hofaabasics.platform.security;

import com.hofaabasics.platform.aop.AuditTrail;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Step 6.11d: a 403 under /api/admin/** is recorded as ACCESS_DENIED, then answered exactly as before. */
public class AuditingAccessDeniedHandler implements AccessDeniedHandler {

    private static final Logger log = LoggerFactory.getLogger(AuditingAccessDeniedHandler.class);
    private static final int MAX_RESOURCE = 100;                  // audit_entry.resource_id is VARCHAR(100)

    private final AccessDeniedHandler respond = new BearerTokenAccessDeniedHandler();   // today's 403, unchanged
    private final ObjectProvider<AuditTrail> trail;
    private final ObjectProvider<PlatformTransactionManager> transactions;

    public AuditingAccessDeniedHandler(ObjectProvider<AuditTrail> trail,
                                       ObjectProvider<PlatformTransactionManager> transactions) {
        this.trail = trail;
        this.transactions = transactions;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException denied)
            throws IOException, ServletException {
        if (request.getRequestURI().startsWith("/api/admin/")) {
            try {
                record(request);
            } catch (RuntimeException e) {                        // recording must never change the answer
                log.warn("Could not record denied access to {} {}: {}", request.getMethod(), request.getRequestURI(), e.toString());
            }
        }
        respond.handle(request, response, denied);
    }

    private void record(HttpServletRequest request) {
        AuditTrail audit = trail.getIfAvailable();
        if (audit == null) return;
        String endpoint = request.getMethod() + " " + request.getRequestURI();          // the path only, never the query string
        String resource = endpoint.length() > MAX_RESOURCE ? endpoint.substring(0, MAX_RESOURCE) : endpoint;
        PlatformTransactionManager tm = transactions.getIfAvailable();
        if (tm == null) {                                         // a service without a database: the log-only trail
            audit.record("ACCESS_DENIED", "endpoint", resource, "DENIED");
            return;
        }
        // the refusal happens in the security filters, outside any transaction; the outbox needs one
        new TransactionTemplate(tm).executeWithoutResult(status -> audit.record("ACCESS_DENIED", "endpoint", resource, "DENIED"));
    }
}