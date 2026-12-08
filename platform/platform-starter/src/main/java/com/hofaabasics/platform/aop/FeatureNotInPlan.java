package com.hofaabasics.platform.aop;

/** Step 1.9 turns this into 403 Problem Details with code FEATURE_NOT_IN_PLAN. */
public class FeatureNotInPlan extends RuntimeException {
    private final String feature;

    public FeatureNotInPlan(String feature) {
        super("Feature not in plan: " + feature);
        this.feature = feature;
    }

    public String feature() { return feature; }
}