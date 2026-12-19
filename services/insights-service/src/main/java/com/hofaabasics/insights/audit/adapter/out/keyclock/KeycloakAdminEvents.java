package com.hofaabasics.insights.audit.adapter.out.keycloak;

import com.hofaabasics.insights.audit.domain.AuditEntry;
import com.hofaabasics.insights.audit.domain.port.out.IdentityEvents;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Keycloak's admin API, with this service's own client-credentials token. The secret and the token are never logged. */
@Component
class KeycloakAdminEvents implements IdentityEvents {

    private static final int PAGE = 100;

    private final RestClient http = RestClient.create();
    private final JsonMapper json;
    private final KeycloakEventMapper mapper;
    private final String baseUrl, realm, clientId, clientSecret;

    KeycloakAdminEvents(JsonMapper json,
                        @Value("${hofaa.keycloak-events.base-url}") String baseUrl,
                        @Value("${hofaa.keycloak-events.realm}") String realm,
                        @Value("${hofaa.keycloak-events.client-id}") String clientId,
                        @Value("${hofaa.keycloak-events.client-secret:}") String clientSecret,
                        @Value("${hofaa.tenant.default:hofaa}") String tenantId) {
        this.json = json;
        this.mapper = new KeycloakEventMapper(json, tenantId);
        this.baseUrl = baseUrl;
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    @Override
    public boolean configured() { return !clientSecret.isBlank(); }

    @Override
    public List<AuditEntry> since(Instant from) {
        String token = token();
        List<AuditEntry> out = new ArrayList<>();
        out.addAll(all("/events?type=LOGIN&type=LOGIN_ERROR", from, token, mapper::userEvents));
        out.addAll(all("/admin-events?resourceTypes=REALM_ROLE_MAPPING", from, token, mapper::adminEvents));
        return out;
    }

    private List<AuditEntry> all(String path, Instant from, String token, Function<String, KeycloakEventMapper.Page> map) {
        List<AuditEntry> out = new ArrayList<>();
        for (int first = 0; ; first += PAGE) {
            String body = http.get()
                    .uri(baseUrl + "/admin/realms/" + realm + path + "&dateFrom=" + from.toEpochMilli() + "&first=" + first + "&max=" + PAGE)
                    .header("Authorization", "Bearer " + token)
                    .retrieve().body(String.class);
            KeycloakEventMapper.Page page = map.apply(body);
            out.addAll(page.entries());
            if (page.read() < PAGE) return out;                  // a short page is the last one
        }
    }

    private String token() {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        String body = http.post().uri(baseUrl + "/realms/" + realm + "/protocol/openid-connect/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form)
                .retrieve().body(String.class);
        return json.readValue(body, JsonNode.class).get("access_token").asString();
    }
}