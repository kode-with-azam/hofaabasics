package com.hofaabasics.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Set;

import com.hofaabasics.platform.test.ConstraintNames;
import com.hofaabasics.platform.test.StandardColumns;

import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = "INVENTORY_DB_PASSWORD=not-used-in-tests")
@Testcontainers
class ConstraintNamesIT {

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"))
            .withStartupTimeout(Duration.ofMinutes(3));

    @Autowired DataSource dataSource;

    @Test
    void everyConstraintAndIndexIsNamed() throws Exception {
        assertThat(ConstraintNames.violations(dataSource, "inventory"))
                .as("rename these in a new migration (pk_/uk_/ux_/fk_/ck_/ex_/ix_)")
                .isEmpty();
    }

    @Test
    void everyBusinessTableHasTheStandardColumns() throws Exception {
        Set<String> exempt = Set.of(
                "inventory.processed_event",   // plumbing: which events this service has handled; deleted after the redelivery window (Step 6.13)
                "inventory.shedlock"); // Step 6.13: ShedLock's own table layout
        assertThat(StandardColumns.violations(dataSource, exempt, "inventory"))
                .as("add the standard columns, or exempt the table here with a reason")
                .isEmpty();
    }
}