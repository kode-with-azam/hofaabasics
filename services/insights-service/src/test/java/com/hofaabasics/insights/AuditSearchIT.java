package com.hofaabasics.insights;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hofaabasics.insights.audit.domain.AuditEntry;
import com.hofaabasics.insights.audit.domain.port.in.AppendAuditEntryUseCase;
import com.hofaabasics.insights.audit.domain.port.in.InvalidAuditCursorException;
import com.hofaabasics.insights.audit.domain.port.in.SearchAuditTrailUseCase;
import com.hofaabasics.insights.audit.domain.port.in.SearchAuditTrailUseCase.AuditItem;
import com.hofaabasics.insights.audit.domain.port.in.SearchAuditTrailUseCase.AuditPage;
import com.hofaabasics.insights.audit.domain.port.in.SearchAuditTrailUseCase.AuditQuery;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = "INSIGHTS_DB_PASSWORD=not-used-in-tests")    // same properties as the other ITs: one shared context
@Import(TestcontainersConfiguration.class)
class AuditSearchIT {

    @Autowired AppendAuditEntryUseCase append;
    @Autowired SearchAuditTrailUseCase search;

    @Test
    void pagesWalkTheWholeTrailNewestFirstWithNoGapsOrRepeats() {
        String shop = shop();
        List<UUID> written = write(shop, 5, "PRICE_CHANGED");                // oldest first

        List<UUID> read = new ArrayList<>();
        String after = null;
        int pages = 0;
        do {
            AuditPage page = search.search(query(shop, null, after, 2));
            page.entries().forEach(item -> read.add(item.entry().id()));
            after = page.next();
            pages++;
        } while (after != null);

        assertThat(pages).isEqualTo(3);                                       // 2 + 2 + 1
        assertThat(read).containsExactlyElementsOf(written.reversed());       // newest first, each exactly once
    }

    @Test
    void filtersNarrowTheResultAndAnotherShopIsNeverVisible() {
        String shop = shop(), other = shop();
        write(shop, 2, "PRICE_CHANGED");
        List<UUID> refunds = write(shop, 1, "PAYMENT_REFUNDED");
        write(other, 3, "PAYMENT_REFUNDED");

        AuditPage page = search.search(query(shop, "PAYMENT_REFUNDED", null, 50));

        assertThat(page.entries()).extracting(item -> item.entry().id()).containsExactlyElementsOf(refunds);
        assertThat(page.next()).isNull();
        assertThat(search.search(query(shop, null, null, 50)).entries())
                .extracting(item -> item.entry().tenantId()).containsOnly(shop);
    }

    @Test
    void aCursorThatWasNotIssuedIsRejected() {
        assertThatThrownBy(() -> search.search(query(shop(), null, "not-a-cursor", 10)))
                .isInstanceOf(InvalidAuditCursorException.class);
    }

    // --- helpers -------------------------------------------------------------------------------------------

    private static String shop() { return "shop-" + UUID.randomUUID().toString().substring(0, 8); }

    private static AuditQuery query(String shop, String action, String after, int limit) {
        return new AuditQuery(shop, null, null, null, action, null, null, after, limit);
    }

    /** Appends n entries one second apart, oldest first, and returns their ids in that order. */
    private List<UUID> write(String shop, int n, String action) {
        Instant start = Instant.now().truncatedTo(ChronoUnit.MICROS).minusSeconds(60);
        List<UUID> ids = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            UUID id = UUID.randomUUID();
            append.append(new AuditEntry(id, shop, start.plusSeconds(i), "staff-1", "STAFF", action, "price",
                    "LAP-001", "SUCCESS", "test", null, Map.of("toCents", 119900)));
            ids.add(id);
        }
        return ids;
    }
}