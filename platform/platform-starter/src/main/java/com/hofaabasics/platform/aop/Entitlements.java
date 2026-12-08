package com.hofaabasics.platform.aop;

/** Which features a shop's plan includes. Allows everything until Phase S2. */
public interface Entitlements {
    boolean has(String tenantId, String feature);
}