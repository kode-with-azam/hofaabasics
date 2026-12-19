package com.hofaabasics.insights.audit.domain.port.out;

import java.time.Instant;
import java.util.Optional;

public interface ImportCheckpoints {
    Optional<Instant> readUntil(String source);
    void save(String source, Instant readUntil);
}