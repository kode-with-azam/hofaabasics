package com.hofaabasics.insights.audit.adapter.out.keycloak;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.insights.audit.domain.AuditEntry;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class KeycloakEventMapperTest {

    private final KeycloakEventMapper mapper = new KeycloakEventMapper(JsonMapper.builder().build(), "hofaa");

    @Test
    void aLoginKeepsIdsAndClientButNeverUsernameOrIp() {
        var page = mapper.userEvents("""
            [{"id":"7d6c2a10-1111-4b7d-9a3f-2d8e5b6c7a10","time":1766130000000,"type":"LOGIN","clientId":"hofaa-web",
              "userId":"0304699e-7015-4abc-9805-b2e36805f67d","ipAddress":"10.0.0.7",
              "details":{"username":"bob","auth_method":"openid-connect"}}]""");

        AuditEntry e = page.entries().getFirst();
        assertThat(e.action()).isEqualTo("LOGIN");
        assertThat(e.outcome()).isEqualTo("SUCCESS");
        assertThat(e.actorId()).isEqualTo("0304699e-7015-4abc-9805-b2e36805f67d");
        assertThat(e.sourceService()).isEqualTo("keycloak");
        assertThat(e.details()).isEqualTo(Map.of("clientId", "hofaa-web"));
        assertThat(e.toString()).doesNotContain("bob").doesNotContain("10.0.0.7");   // nothing personal survives
    }

    @Test
    void aFailedLoginForAnUnknownUserIsStillRecorded() {
        var page = mapper.userEvents("""
            [{"time":1766130001000,"type":"LOGIN_ERROR","clientId":"hofaa-web","error":"user_not_found",
              "details":{"username":"guess@example.com"}}]""");

        AuditEntry e = page.entries().getFirst();
        assertThat(e.outcome()).isEqualTo("FAILED");
        assertThat(e.actorId()).isEqualTo("unknown");
        assertThat(e.details()).containsEntry("error", "user_not_found");
        assertThat(e.toString()).doesNotContain("guess@example.com");
    }

    @Test
    void aRoleGrantNamesTheUserAndTheRolesAndTheAdminWhoDidIt() {
        var page = mapper.adminEvents("""
            [{"time":1766130002000,"operationType":"CREATE","resourceType":"REALM_ROLE_MAPPING",
              "resourcePath":"users/456a80c8-af1e-42f8-a593-06eab2284568/role-mappings/realm",
              "authDetails":{"userId":"0304699e-7015-4abc-9805-b2e36805f67d","ipAddress":"10.0.0.7"},
              "representation":"[{\\"id\\":\\"r1\\",\\"name\\":\\"tenant-admin\\"}]"}]""");

        AuditEntry e = page.entries().getFirst();
        assertThat(e.action()).isEqualTo("ROLE_GRANTED");
        assertThat(e.resourceId()).isEqualTo("456a80c8-af1e-42f8-a593-06eab2284568");
        assertThat(e.actorId()).isEqualTo("0304699e-7015-4abc-9805-b2e36805f67d");
        assertThat(e.details()).isEqualTo(Map.of("roles", List.of("tenant-admin")));
    }

    @Test
    void theSameEventReadTwiceGetsTheSameId() {
        String body = """
            [{"time":1766130001000,"type":"LOGIN_ERROR","clientId":"hofaa-web","error":"user_not_found"}]""";
        assertThat(mapper.userEvents(body).entries().getFirst().id())
                .isEqualTo(mapper.userEvents(body).entries().getFirst().id());   // no Keycloak id: derived, stable
    }

    @Test
    void otherEventTypesAreCountedButNotKept() {
        var page = mapper.userEvents("""
            [{"time":1,"type":"CODE_TO_TOKEN","userId":"u"}]""");
        assertThat(page.read()).isEqualTo(1);
        assertThat(page.entries()).isEmpty();
    }
}