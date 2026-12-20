package com.hofaabasics.insights;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.insights.audit.domain.AuditEntry;
import com.hofaabasics.insights.audit.domain.port.in.AppendAuditEntryUseCase;
import com.hofaabasics.insights.audit.domain.port.in.MaintainAuditPartitionsUseCase;
import com.hofaabasics.insights.audit.domain.port.in.MaintainAuditPartitionsUseCase.PartitionResult;
import com.hofaabasics.insights.audit.domain.port.in.VerifyAuditChainUseCase;
import com.hofaabasics.insights.audit.domain.port.out.AuditPartitions;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = "INSIGHTS_DB_PASSWORD=not-used-in-tests")    // same properties as the other ITs: one shared context
@Import(TestcontainersConfiguration.class)
class AuditPartitionIT {

    @Autowired MaintainAuditPartitionsUseCase maintenance;
    @Autowired AuditPartitions partitions;
    @Autowired AppendAuditEntryUseCase append;
    @Autowired VerifyAuditChainUseCase verify;

    @Test
    void monthsAheadAreCreatedAndOnlyFullyVerifiedOldMonthsAreDropped() {
        YearMonth now = YearMonth.now(ZoneOffset.UTC);
        YearMonth verifiedMonth = YearMonth.of(2018, 1), unverifiedMonth = YearMonth.of(2018, 2);   // both past 7 years
        partitions.create(verifiedMonth);
        partitions.create(unverifiedMonth);

        String checked = shop();
        entry(checked, verifiedMonth);
        verify.checkAll();                                            // moves this shop's checkpoint past its entry
        String unchecked = shop();
        entry(unchecked, unverifiedMonth);                            // written after the check: not verified yet

        PartitionResult result = maintenance.maintain(now);

        assertThat(partitions.existing()).contains(now, now.plusMonths(3));
        assertThat(result.dropped()).contains(verifiedMonth);
        assertThat(result.keptUnverified()).contains(unverifiedMonth);
        assertThat(partitions.existing()).doesNotContain(verifiedMonth).contains(unverifiedMonth);
        assertThat(verify.firstBroken(checked)).isEmpty();            // its chain still holds without the dropped entry
    }

    private static String shop() { return "shop-" + UUID.randomUUID().toString().substring(0, 8); }

    private void entry(String shop, YearMonth month) {
        append.append(new AuditEntry(UUID.randomUUID(), shop, month.atDay(15).atStartOfDay().toInstant(ZoneOffset.UTC),
                "staff-1", "STAFF", "PRICE_CHANGED", "price", "LAP-001", "SUCCESS", "test", null, Map.of("toCents", 100)));
    }
}