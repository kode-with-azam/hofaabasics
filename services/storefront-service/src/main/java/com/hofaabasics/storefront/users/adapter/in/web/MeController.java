package com.hofaabasics.storefront.users.adapter.in.web;

import com.hofaabasics.storefront.users.application.MyProfileService;
import java.util.Optional;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class MeController {

    record MeResponse(String id, String displayName, String email) {}

    private final MyProfileService profiles;

    MeController(MyProfileService profiles) { this.profiles = profiles; }

    /** Any logged-in caller; they only ever see their own profile, because the ID is the token's sub. */
    @GetMapping("/api/users/me")
    MeResponse me(@AuthenticationPrincipal Jwt jwt) {      // Spring hands over the already-verified token
        String name = Optional.ofNullable(jwt.getClaimAsString("name"))          // "Alice Tester"
                .orElse(jwt.getClaimAsString("preferred_username"));              // fallback: the username
        var profile = profiles.me(jwt.getSubject(), name, jwt.getClaimAsString("email"));
        return new MeResponse(profile.subject(), profile.displayName(), profile.email());
    }
}