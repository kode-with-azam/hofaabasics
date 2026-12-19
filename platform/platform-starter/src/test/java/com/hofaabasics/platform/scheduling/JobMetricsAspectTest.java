package com.hofaabasics.platform.scheduling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

class JobMetricsAspectTest {

    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();

    public static class Jobs {                                         // public: the proxy subclasses it
        @SchedulerLock(name = "counting")
        public int counting() { return 7; }

        @SchedulerLock(name = "failing")
        public int failing() { throw new IllegalStateException("boom"); }
    }

    @Test
    void aSuccessfulRunRecordsItsTimeAndItems() {
        jobs().counting();

        assertThat(meters.get("hofaa.job.last.success.timestamp").tag("job", "counting").gauge().value()).isPositive();
        assertThat(meters.get("hofaa.job.items").tag("job", "counting").counter().count()).isEqualTo(7);
    }

    @Test
    void aFailedRunRecordsNothing() {
        assertThatThrownBy(() -> jobs().failing()).isInstanceOf(IllegalStateException.class);

        assertThat(meters.find("hofaa.job.last.success.timestamp").tag("job", "failing").gauge()).isNull();
    }

    private Jobs jobs() {
        var beans = new StaticListableBeanFactory();
        beans.addBean("meters", meters);
        var proxy = new AspectJProxyFactory(new Jobs());
        proxy.addAspect(new JobMetricsAspect(beans.getBeanProvider(io.micrometer.core.instrument.MeterRegistry.class)));
        return proxy.getProxy();
    }
}