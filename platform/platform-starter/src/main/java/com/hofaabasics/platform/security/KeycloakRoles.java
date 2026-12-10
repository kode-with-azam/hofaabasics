package com.hofaabasics.platform.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** Keycloak puts roles in realm_access.roles; Spring wants ROLE_x authorities. "customer" -> ROLE_customer. */
public class KeycloakRoles implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        Object roles = realmAccess == null ? null : realmAccess.get("roles");
        Collection<?> names = roles instanceof Collection<?> c ? c : List.of();   // a token without roles gets none, not an error
        var authorities = names.stream()
                .map(name -> new SimpleGrantedAuthority("ROLE_" + name))
                .toList();
        // getName() is the username, for logs; the customer ID everywhere else is jwt.getSubject() (Step 3.2)
        return new JwtAuthenticationToken(jwt, authorities, jwt.getClaimAsString("preferred_username"));
    }
}