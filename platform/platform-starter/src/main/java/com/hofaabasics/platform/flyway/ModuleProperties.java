package com.hofaabasics.platform.flyway;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** hofaa.modules.schemas: [pricing, users] -> one Flyway run per module schema (Step 1.11). */
@ConfigurationProperties("hofaa.modules")
public record ModuleProperties(List<String> schemas) {
    public ModuleProperties { schemas = schemas == null ? List.of() : List.copyOf(schemas); }
}