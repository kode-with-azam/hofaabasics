package com.hofaabasics.platform.flyway;

import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;

/**
 * Active only in services that list module schemas. Each module keeps its migrations in
 * db/migration/<schema>/ and gets its own Flyway run and its own history table in its schema.
 */
@AutoConfiguration
@ConditionalOnClass(Flyway.class)
@ConditionalOnProperty(prefix = "hofaa.modules", name = "schemas[0]")
@EnableConfigurationProperties(ModuleProperties.class)
public class PlatformFlywayAutoConfiguration {

    @Bean
    FlywayMigrationStrategy migrateEachModule(ModuleProperties props) {
        return flyway -> props.schemas().forEach(schema -> Flyway.configure()
                .configuration(flyway.getConfiguration())    // same datasource and settings...
                .schemas(schema).defaultSchema(schema)       // ...but this module's schema, created if missing
                .locations("classpath:db/migration/" + schema)
                .load()
                .migrate());
    }
}