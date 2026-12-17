package com.hofaabasics.order.ordering.adapter.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on @Scheduled methods: the outbox relay (Step 6.5); ShedLock-guarded jobs follow in Step 6.10. */
@Configuration
@EnableScheduling
class SchedulingConfig {}