package com.hofaabasics.storefront.pricing.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.storefront.pricing.adapter.out.persistence.PriceHistoryReader.PriceRevision;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = "STOREFRONT_DB_PASSWORD=not-used-in-tests")
@Testcontainers
class PriceHistoryIT {

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"));

    @Container @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0");

    @Autowired PriceJpaRepository prices;
    @Autowired PriceRecycleBin bin;
    @Autowired PriceHistoryReader history;

    @Test
    void everyChangeIsRecordedWithWhoAndWhen() {
        var p = prices.save(PriceEntity.create("SKU-H1", 1999));   // revision 1: created
        p.changeListCents(2499);
        p = prices.save(p);                                          // revision 2: price changed
        p.softDelete("admin-1");
        p = prices.save(p);                                          // revision 3: deleted
        bin.restore(p.getId());                                      // revision 4: restored

        var revisions = history.history(p.getId());

        assertThat(revisions).extracting(PriceRevision::listCents).containsExactly(1999L, 2499L, 2499L, 2499L);
        assertThat(revisions).extracting(PriceRevision::deleted).containsExactly(false, false, true, false);
        assertThat(revisions).extracting(PriceRevision::actor)       // no login in a test, so the system actor
                .allMatch(actor -> actor.startsWith("system:"));
    }

    @Test
    void answersWhatThePriceWasAtAGivenMoment() throws InterruptedException {
        var p = prices.save(PriceEntity.create("SKU-H2", 1999));
        Thread.sleep(20);                       // revision timestamps are in milliseconds
        Instant beforeChange = Instant.now();
        Thread.sleep(20);
        p.changeListCents(2499);
        prices.save(p);

        assertThat(history.listCentsAt(p.getId(), beforeChange)).contains(1999L);
        assertThat(history.listCentsAt(p.getId(), Instant.now())).contains(2499L);
    }
}