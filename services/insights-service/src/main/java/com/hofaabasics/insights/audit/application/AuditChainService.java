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
        return verify(tenantId).broken();
    }


    @Override
    @Transactional                                                    // writes the checkpoints
    public ChainCheck checkAll() {
        Map<String, UUID> broken = new TreeMap<>();
        List<String> shops = ledger.tenants();
        for (String shop : shops) {
            Verification result = verify(shop);
            if (result.broken().isPresent()) {
                broken.put(shop, result.broken().get());              // checkpoint stays: reported again tomorrow
            } else if (result.lastVerified() != null) {
                ledger.saveCheckpoint(shop, result.lastVerified().seq(), result.lastVerified().hash());
            }
        }
        return new ChainCheck(shops.size(), broken);
    }

    /** From the shop's checkpoint (or the start): every later entry must follow on, link and hash correctly. */
    private Verification verify(String tenantId) {
        Optional<AuditLedger.Checkpoint> from = ledger.checkpoint(tenantId);
        String expectedPrev = from.map(AuditLedger.Checkpoint::hash).orElse(null);
        long expectedSeq = from.map(AuditLedger.Checkpoint::seq).orElse(0L) + 1;
        StoredEntry last = null;
        for (StoredEntry stored : ledger.chain(tenantId, expectedSeq - 1)) {
            boolean intact = stored.seq() == expectedSeq
                    && Objects.equals(stored.prevHash(), expectedPrev)
                    && stored.hash().equals(hasher.hash(stored.prevHash(), stored.seq(), stored.entry()));
            if (!intact) return new Verification(Optional.of(stored.entry().id()), null);
            expectedPrev = stored.hash();
            expectedSeq++;
            last = stored;
        }
        return new Verification(Optional.empty(), last);
    }

    private record Verification(Optional<UUID> broken, StoredEntry lastVerified) {}
}