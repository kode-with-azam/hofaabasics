package com.hofaabasics.order;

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
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(properties = "ORDERS_DB_PASSWORD=not-used-in-tests")
@Testcontainers
class ConstraintNamesIT {

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"))
            .withStartupTimeout(Duration.ofMinutes(3));

    @Autowired DataSource dataSource;
    @Autowired JdbcTemplate jdbc;

    @Test
    void everyConstraintAndIndexIsNamed() throws Exception {
        assertThat(ConstraintNames.violations(dataSource, "orders"))
                .as("rename these in a new migration (pk_/uk_/ux_/fk_/ck_/ex_/ix_)")
                .isEmpty();
    }

    @Test
    void everyBusinessTableHasTheStandardColumns() throws Exception {
        var exempt = Set.of(
            "orders.sales_tax_rate",      // reference data: the same for every shop, changed only by migrations
            "orders.order_lines",         // written only with its order, never alone; the order row records who and when
            "orders.outbox",              // plumbing: event rows written with the change they describe, deleted after a few days (Step 6.13); tenant travels as a Kafka header from Phase S1
            "orders.idempotency_key",    // plumbing: remembers one request's result for 24 h; the order row records who and when         
            "orders.shedlock");          // plumbing: one lock row per scheduled job
        assertThat(StandardColumns.violations(dataSource, exempt, "orders"))
                .as("add the standard columns, or exempt the table here with a reason")
                .isEmpty();
    }

    @Test
    void aNewTableWithoutTenantIdIsCaught() throws Exception {
        jdbc.execute("CREATE TABLE orders.proof_no_tenant (id UUID, CONSTRAINT pk_proof_no_tenant PRIMARY KEY (id))");
        try {
            assertThat(StandardColumns.violations(dataSource, Set.of(), "orders"))
                    .anyMatch(line -> line.startsWith("orders.proof_no_tenant") && line.contains("tenant_id"));
        } finally {
            jdbc.execute("DROP TABLE orders.proof_no_tenant");   // leave the database as Flyway made it
        }
    }
}