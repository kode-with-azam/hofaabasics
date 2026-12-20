package com.hofaabasics.insights.audit.domain.port.out;

import com.hofaabasics.insights.audit.domain.AuditEntry;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuditLedger {
    void lockChain(String tenantId);                       // until the transaction ends
    Optional<ChainHead> head(String tenantId);
    boolean insert(AuditEntry entry, long seq, String prevHash, String hash);   // false = already stored
    void advance(String tenantId, UUID lastId, long seq, String hash);
    List<StoredEntry> chain(String tenantId, long afterSeq);    // entries after afterSeq, in chain order
    Optional<Checkpoint> checkpoint(String tenantId);
    void saveCheckpoint(String tenantId, long seq, String hash);
    record Checkpoint(long seq, String hash) {}
    List<String> tenants();                                // every shop that has a chain
    record ChainHead(long lastSeq, String lastHash) {}
    record StoredEntry(AuditEntry entry, long seq, String prevHash, String hash) {}
}