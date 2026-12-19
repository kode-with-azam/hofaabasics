package com.hofaabasics.platform.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.platform.aop.AuditTrail;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.PlatformTransactionManager;

class AuditingAccessDeniedHandlerTest {

    private final List<String> recorded = new ArrayList<>();
    private final AuditTrail trail = (action, type, id, outcome) -> recorded.add(action + "|" + type + "|" + id + "|" + outcome);

    @Test
    void aRefusedAdminCallIsRecordedAndStillGets403() throws Exception {
        var response = handle(trail, "PUT", "/api/admin/prices/LAP-001", "q=secret");

        assertThat(recorded).containsExactly("ACCESS_DENIED|endpoint|PUT /api/admin/prices/LAP-001|DENIED");   // no query string
        assertThat(response.getStatus()).isEqualTo(403);
    }

    @Test
    void aRefusalOutsideAdminIsNotRecorded() throws Exception {
        var response = handle(trail, "GET", "/actuator/env", null);

        assertThat(recorded).isEmpty();
        assertThat(response.getStatus()).isEqualTo(403);
    }

    @Test
    void aBrokenTrailNeverChangesTheAnswer() throws Exception {
        AuditTrail broken = (action, type, id, outcome) -> { throw new IllegalStateException("outbox down"); };

        assertThat(handle(broken, "PUT", "/api/admin/prices/LAP-001", null).getStatus()).isEqualTo(403);
    }

    private static MockHttpServletResponse handle(AuditTrail trail, String method, String path, String query) throws Exception {
        var beans = new StaticListableBeanFactory();
        beans.addBean("trail", trail);                                   // no transaction manager: records directly
        var handler = new AuditingAccessDeniedHandler(beans.getBeanProvider(AuditTrail.class),
                beans.getBeanProvider(PlatformTransactionManager.class));
        var request = new MockHttpServletRequest(method, path);
        request.setQueryString(query);
        var response = new MockHttpServletResponse();
        handler.handle(request, response, new AccessDeniedException("denied"));
        return response;
    }
}