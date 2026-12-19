package com.hofaabasics.platform.scheduling;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Step 6.12: every locked job reports hofaa_job_last_success_timestamp_seconds and hofaa_job_items_total,
 * tagged with its ShedLock name. Runs inside the lock, so only the instance that ran records anything.
 */
@Aspect
public class JobMetricsAspect {

    private final ObjectProvider<MeterRegistry> registry;
    private final Map<String, AtomicLong> lastSuccess = new ConcurrentHashMap<>();   // strong refs: gauges hold weak ones

    public JobMetricsAspect(ObjectProvider<MeterRegistry> registry) { this.registry = registry; }

    @Around("@annotation(lock)")
    public Object report(ProceedingJoinPoint job, SchedulerLock lock) throws Throwable {
        Object result = job.proceed();            // a failure throws past this point: the timestamp stays where it was
        MeterRegistry meters = registry.getIfAvailable();
        if (meters != null) {
            lastSuccess.computeIfAbsent(lock.name(), name -> {
                AtomicLong seconds = new AtomicLong();
                Gauge.builder("hofaa.job.last.success.timestamp", seconds, AtomicLong::get)
                        .baseUnit("seconds").tag("job", name)
                        .description("When this job last finished without an error")
                        .register(meters);
                return seconds;
            }).set(Instant.now().getEpochSecond());
            if (result instanceof Number items) {
                meters.counter("hofaa.job.items", "job", lock.name()).increment(items.doubleValue());
            }
        }
        return result;
    }
}