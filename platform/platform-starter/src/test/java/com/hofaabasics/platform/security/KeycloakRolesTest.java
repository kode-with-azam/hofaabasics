package com.hofaabasics.platform.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class KeycloakRolesTest {

    private static Jwt.Builder token() {
        return Jwt.withTokenValue("not-checked-here").header("alg", "none")
                .subject("3f1c-sub").claim("preferred_username", "alice");
    }

    @Test
    void realmRolesBecomeSpringRoles() {
        var jwt = token().claim("realm_access", Map.of("roles", List.of("customer", "tenant-admin"))).build();
        var auth = new KeycloakRoles().convert(jwt);
        assertThat(auth.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_customer", "ROLE_tenant-admin");
        assertThat(auth.getName()).isEqualTo("alice");
    }

    @Test
    void aTokenWithoutRolesGetsNoneAndNoError() {
        assertThat(new KeycloakRoles().convert(token().build()).getAuthorities()).isEmpty();
    }
}