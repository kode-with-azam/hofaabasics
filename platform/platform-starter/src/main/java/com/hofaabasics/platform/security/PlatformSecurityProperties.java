package com.hofaabasics.platform.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * hofaa.security.public-get-paths: GET requests anyone may make (storefront: product pages).
 * hofaa.security.public-paths:     any method, no token (payment: the provider's webhook, protected by its signature).
 */
@ConfigurationProperties("hofaa.security")
public record PlatformSecurityProperties(List<String> publicGetPaths, List<String> publicPaths) {
    public PlatformSecurityProperties {
        publicGetPaths = publicGetPaths == null ? List.of() : List.copyOf(publicGetPaths);
        publicPaths = publicPaths == null ? List.of() : List.copyOf(publicPaths);
    }
}