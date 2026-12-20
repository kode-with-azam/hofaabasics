package com.hofaabasics.insights;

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

@SpringBootTest(properties = "INSIGHTS_DB_PASSWORD=not-used-in-tests")
@Testcontainers
class ConstraintNamesIT {

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"))
            .withStartupTimeout(Duration.ofMinutes(3));

    @Autowired DataSource dataSource;

    @Test
    void everyConstraintAndIndexIsNamed() throws Exception {
        assertThat(ConstraintNames.violations(dataSource, "audit"))
                .filteredOn(v -> !v.matches(".*audit_entry_\\d{4}_\\d{2}.*"))   // partitions: Postgres names their key indexes itself
                .as("rename these in a new migration (pk_/uk_/ux_/fk_/ck_/ex_/ix_)")
                .isEmpty();
    }

    @Test
    void everyBusinessTableHasTheStandardColumns() throws Exception {
        Set<String> exempt = Set.of(
                "audit.audit_entry",    // append-only log: its own actor/time columns; no updates, so no updated_*
                "audit.chain_head",     // plumbing: the latest hash per shop
                "audit.shedlock",      // Step 6.11d: ShedLock's own table layout
                "audit.import_checkpoint",  // plumbing: import position per source
                "audit.chain_checkpoint");  // plumbing: verified position per shop
        assertThat(StandardColumns.violations(dataSource, exempt, "audit"))
                .filteredOn(v -> !v.matches(".*audit_entry_\\d{4}_\\d{2}.*"))   // partitions follow their parent
                .as("add the standard columns, or exempt the table here with a reason")
                .isEmpty();
    }
}