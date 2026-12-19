package com.hofaabasics.insights.audit.domain.port.in;

public interface ImportIdentityEventsUseCase {

    ImportResult importNew();

    record ImportResult(int fetched, int appended) {}
}