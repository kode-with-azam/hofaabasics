package com.hofaabasics.platform.aop;

import com.hofaabasics.platform.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

@Aspect
@RequiredArgsConstructor
@Order(Ordered.HIGHEST_PRECEDENCE + 10)   // outermost: refuse before a transaction is even opened
class RequiresFeatureAspect {
    private final Entitlements entitlements;

    @Before("@annotation(feature)")
    public void check(RequiresFeature feature) {
        if (!entitlements.has(TenantContext.current(), feature.value())) {
            throw new FeatureNotInPlan(feature.value());
        }
    }
}