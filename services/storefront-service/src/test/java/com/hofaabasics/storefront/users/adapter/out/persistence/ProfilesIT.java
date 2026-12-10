package com.hofaabasics.storefront.users.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.storefront.users.domain.Profile;
import com.hofaabasics.storefront.users.domain.port.out.Profiles;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = "STOREFRONT_DB_PASSWORD=not-used-in-tests")
@Testcontainers
class ProfilesIT {

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"));

    @Container @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0");

    @Autowired Profiles profiles;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() { jdbc.update("DELETE FROM users.customer"); }

    private int rows(String id) {
        return jdbc.queryForObject("SELECT count(*) FROM users.customer WHERE id = ?", Integer.class, id);
    }

    @Test
    void theFirstCallCreatesTheProfile() {
        var me = profiles.findOrCreate(new Profile("sub-alice", "Alice Tester", "alice@example.com"));

        assertThat(me).isEqualTo(new Profile("sub-alice", "Alice Tester", "alice@example.com"));
        assertThat(rows("sub-alice")).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT created_by FROM users.customer WHERE id = 'sub-alice'", String.class))
                .isEqualTo("sub-alice");                                   // the customer created their own profile
    }

    @Test
    void laterCallsReturnTheStoredProfile() {
        profiles.findOrCreate(new Profile("sub-alice", "Alice Tester", "alice@example.com"));

        var again = profiles.findOrCreate(new Profile("sub-alice", "Alice T. (changed in Keycloak)", "alice@example.com"));

        assertThat(again.displayName()).isEqualTo("Alice Tester");        // the existing row wins
        assertThat(rows("sub-alice")).isEqualTo(1);
    }

    @Test
    void twoSimultaneousFirstCallsCreateExactlyOneRow() throws Exception {
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            Future<Profile> a = pool.submit(() -> { start.await(); return profiles.findOrCreate(new Profile("sub-bob", "Bob Tester", "bob@example.com")); });
            Future<Profile> b = pool.submit(() -> { start.await(); return profiles.findOrCreate(new Profile("sub-bob", "Bob Tester", "bob@example.com")); });
            start.countDown();                                             // release both threads at the same moment

            assertThat(a.get()).isEqualTo(b.get());                        // neither failed, both see the same profile
        }
        assertThat(rows("sub-bob")).isEqualTo(1);
    }
}