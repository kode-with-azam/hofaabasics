package com.hofaabasics.insights.audit.domain.port.in;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface VerifyAuditChainUseCase {

    /** The first entry whose link, position or hash does not match; empty if the shop's chain is intact. */
    Optional<UUID> firstBroken(String tenantId);

    /** Every shop's chain: how many were checked, and the broken ones with their first bad entry. */
    ChainCheck checkAll();

    record ChainCheck(int shopsChecked, Map<String, UUID> broken) {}
}