package com.hofaabasics.insights.audit.application;

import com.hofaabasics.insights.audit.domain.AuditEntry;
import com.hofaabasics.insights.audit.domain.port.in.AppendAuditEntryUseCase;
import com.hofaabasics.insights.audit.domain.port.in.VerifyAuditChainUseCase;
import com.hofaabasics.insights.audit.domain.port.out.AuditLedger;
import com.hofaabasics.insights.audit.domain.port.out.AuditLedger.ChainHead;
import com.hofaabasics.insights.audit.domain.port.out.AuditLedger.StoredEntry;
import java.util.Objects;
import java.util.Optional;
import java.util.Map;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AuditChainService implements AppendAuditEntryUseCase, VerifyAuditChainUseCase {

    private final AuditLedger ledger;
    private final AuditHasher hasher;

    AuditChainService(AuditLedger ledger, AuditHasher hasher) {
        this.ledger = ledger;
        this.hasher = hasher;
    }

    @Override
    @Transactional
    public boolean append(AuditEntry entry) {
        ledger.lockChain(entry.tenantId());                                // one writer per shop until commit
        Optional<ChainHead> head = ledger.head(entry.tenantId());
        long seq = head.map(ChainHead::lastSeq).orElse(0L) + 1;
        String prevHash = head.map(ChainHead::lastHash).orElse(null);
        String hash = hasher.hash(prevHash, seq, entry);
        if (!ledger.insert(entry, seq, prevHash, hash)) return false;      // a redelivery: the head stays where it is
        ledger.advance(entry.tenantId(), entry.id(), seq, hash);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> firstBroken(String tenantId) {
        String expectedPrev = null;
        long expectedSeq = 1;
        for (StoredEntry stored : ledger.chain(tenantId)) {
            boolean intact = stored.seq() == expectedSeq                                     // nothing missing or reordered
                    && Objects.equals(stored.prevHash(), expectedPrev)                       // linked to the previous entry
                    && stored.hash().equals(hasher.hash(stored.prevHash(), stored.seq(), stored.entry()));   // unchanged
            if (!intact) return Optional.of(stored.entry().id());
            expectedPrev = stored.hash();
            expectedSeq++;
        }
        return Optional.empty();
    }

    @Override
    @Transactional(readOnly = true)
    public ChainCheck checkAll() {
        Map<String, UUID> broken = new TreeMap<>();
        List<String> shops = ledger.tenants();
        for (String shop : shops) {
            firstBroken(shop).ifPresent(id -> broken.put(shop, id));
        }
        return new ChainCheck(shops.size(), broken);
    }
}