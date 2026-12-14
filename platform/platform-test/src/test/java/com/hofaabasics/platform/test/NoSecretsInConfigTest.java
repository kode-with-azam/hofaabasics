package com.hofaabasics.platform.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NoSecretsInConfigTest {

    @TempDir Path dir;      // JUnit creates an empty folder for each test and deletes it afterwards

    private void write(String file, String content) throws Exception {
        Files.writeString(dir.resolve(file), content);
    }

    @Test
    void referencesWithoutDefaultsPass() throws Exception {
        write("application.yml", """
                spring:
                  datasource:
                    url: jdbc:postgresql://localhost:5432/orders
                    password: ${ORDERS_DB_PASSWORD}
                  security.oauth2.resourceserver.jwt.issuer-uri: ${KEYCLOAK_ISSUER_URI:http://localhost:8180/realms/hofaabasics}
                """);
        assertThat(NoSecretsInConfig.violations(dir)).isEmpty();
    }

    @Test
    void aLiteralPasswordFails() throws Exception {
        write("application.yml", "spring.datasource.password: changeme\n");
        assertThat(NoSecretsInConfig.violations(dir))
                .singleElement().asString().contains("spring.datasource.password").doesNotContain("changeme");
    }

    @Test
    void aReferenceWithADefaultFails() throws Exception {
        write("application.yml", "spring.datasource.password: ${ORDERS_DB_PASSWORD:orders}\n");
        assertThat(NoSecretsInConfig.violations(dir)).hasSize(1);
    }

    @Test
    void credentialsInsideAUriFail() throws Exception {
        write("application.properties", "spring.mongodb.uri=mongodb://app:hunter2@localhost:27017/catalog\n");
        assertThat(NoSecretsInConfig.violations(dir))
                .singleElement().asString().contains("inside a URI").doesNotContain("hunter2");
    }
}