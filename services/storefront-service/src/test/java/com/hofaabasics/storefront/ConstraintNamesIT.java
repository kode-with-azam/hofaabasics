package com.hofaabasics.storefront;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Set;

import com.hofaabasics.platform.test.ConstraintNames;
import com.hofaabasics.platform.test.StandardColumns;

import org.testcontainers.mongodb.MongoDBContainer;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = "STOREFRONT_DB_PASSWORD=not-used-in-tests")
@Testcontainers
class ConstraintNamesIT {

    @Container @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0");

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"))
            .withStartupTimeout(Duration.ofMinutes(3));

    @Autowired DataSource dataSource;

    @Test
    void everyConstraintAndIndexIsNamed() throws Exception {
        assertThat(ConstraintNames.violations(dataSource, "pricing", "users"))
                .as("rename these in a new migration (pk_/uk_/ux_/fk_/ck_/ex_/ix_)")
                .isEmpty();
    }

    @Test
    void everyBusinessTableHasTheStandardColumns() throws Exception {
        var exempt = Set.of(
                "pricing.price_history",      // Envers history: revinfo records who, when and which shop
                "pricing.revinfo",            // Envers revisions: has actor and tenant_id of its own
                "pricing.outbox",             // Step 6.11c: a delivery queue for the platform relay, not business data
                "pricing.shedlock");          // Step 6.11c: ShedLock's own table layout
        assertThat(StandardColumns.violations(dataSource, exempt, "pricing", "users"))
                .as("add the standard columns, or exempt the table here with a reason")
                .isEmpty();
    }
}