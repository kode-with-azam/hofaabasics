package com.hofaabasics.platform.aop;

import lombok.RequiredArgsConstructor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

@Aspect
@RequiredArgsConstructor
@Order(Ordered.LOWEST_PRECEDENCE - 10)   // closer to the method than the transaction (order -100): runs INSIDE it
class AuditAspect {
    private final AuditTrail trail;
    private final SpelArguments spel;

    /** Runs only when the method returned normally; an exception means no audit entry. */
    @AfterReturning(pointcut = "@annotation(audited)", returning = "result")
    public void record(JoinPoint jp, AuditedAction audited, Object result) {
        trail.record(audited.action(), audited.resourceType(), spel.evaluate(audited.resourceId(), jp, result));
    }
}