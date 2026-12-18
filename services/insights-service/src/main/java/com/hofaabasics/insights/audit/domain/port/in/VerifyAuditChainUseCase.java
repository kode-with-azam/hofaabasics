package com.hofaabasics.insights.audit.domain.port.in;

import java.util.Optional;
import java.util.UUID;

public interface VerifyAuditChainUseCase {
    /** The first entry whose link, position or hash does not match; empty if the shop's chain is intact. */
    Optional<UUID> firstBroken(String tenantId);
}