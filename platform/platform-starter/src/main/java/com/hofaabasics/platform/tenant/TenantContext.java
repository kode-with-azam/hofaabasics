package com.hofaabasics.platform.tenant;

/** The current shop. A fixed default until Phase S1 resolves it from the request. */
public final class TenantContext {
    public static final String DEFAULT_TENANT = "hofaa";

    public static String current() { return DEFAULT_TENANT; }

    private TenantContext() {}
}