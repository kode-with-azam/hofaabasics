package com.hofaabasics.insights.audit.adapter.in.web;

import com.hofaabasics.insights.audit.domain.port.in.InvalidAuditCursorException;
import com.hofaabasics.insights.audit.domain.port.in.SearchAuditTrailUseCase;
import com.hofaabasics.insights.audit.domain.port.in.SearchAuditTrailUseCase.AuditPage;
import com.hofaabasics.insights.audit.domain.port.in.SearchAuditTrailUseCase.AuditQuery;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** /api/admin/** is limited to tenant-admin, tenant-support and staff by the platform's security rule. */
@RestController
class AuditController {

    private final SearchAuditTrailUseCase search;
    private final String tenantId;

    AuditController(SearchAuditTrailUseCase search, @Value("${hofaa.tenant.default:hofaa}") String tenantId) {
        this.search = search;
        this.tenantId = tenantId;                     // from the server, never from the request (Phase S1: from the token)
    }

    @GetMapping("/api/admin/audit")
    AuditPage search(@RequestParam(required = false) String resourceType,
                     @RequestParam(required = false) String resourceId,
                     @RequestParam(required = false) String actor,
                     @RequestParam(required = false) String action,
                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
                     @RequestParam(required = false) String after,
                     @RequestParam(defaultValue = "50") int limit) {
        int pageSize = Math.clamp(limit, 1, 200);       // never more than 200 per page, whatever is asked
        try {
            return search.search(new AuditQuery(tenantId, resourceType, resourceId, actor, action, from, to, after, pageSize));
        } catch (InvalidAuditCursorException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "invalid cursor");
        }
    }
}