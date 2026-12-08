package com.hofaabasics.platform.aop;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatNoException;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

class RequiresFeatureAspectTest {
    static class Reports {
        @RequiresFeature("report-pdf")
        public void pdf() {}
    }

    @Configuration
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    static class Config {
        @Bean Entitlements entitlements() { return (tenantId, feature) -> !feature.equals("report-pdf"); }
        @Bean RequiresFeatureAspect aspect(Entitlements e) { return new RequiresFeatureAspect(e); }
        @Bean Reports reports() { return new Reports(); }
    }

    @Test void aFeatureOutsideThePlanIsRefused() {
        try (var ctx = new AnnotationConfigApplicationContext(Config.class)) {
            assertThatThrownBy(() -> ctx.getBean(Reports.class).pdf()).isInstanceOf(FeatureNotInPlan.class);
        }
    }

    @Test void theDefaultEntitlementsAllowEverything() {
        Entitlements defaults = new PlatformAopAutoConfiguration().entitlements();
        assertThatNoException().isThrownBy(() -> {
            if (!defaults.has("hofaa", "report-pdf")) throw new FeatureNotInPlan("report-pdf");
        });
    }
}