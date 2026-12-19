package com.hofaabasics.platform.test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

/** Step 6.12: the rules for every scheduled job, as tests. */
public final class JobRules {

    private static final String SCHEDULED = "org.springframework.scheduling.annotation.Scheduled";
    private static final String LOCKED = "net.javacrumbs.shedlock.spring.annotation.SchedulerLock";

    private JobRules() {}

    public static final ArchRule SCHEDULED_JOBS_ARE_LOCKED = methods()
            .that().areAnnotatedWith(SCHEDULED)
            .should().beAnnotatedWith(LOCKED)
            .because("with two instances, an unlocked job runs twice (Step 6.10)")
            .allowEmptyShould(true);

    public static final ArchRule CRON_JOBS_NAME_A_ZONE = methods()
            .that().areAnnotatedWith(SCHEDULED)
            .should(nameAZoneWhenTheyUseCron())
            .because("a cron without a zone follows the server's clock, which runs an hour twice or never on DST days (Step 6.12)")
            .allowEmptyShould(true);

    private static ArchCondition<JavaMethod> nameAZoneWhenTheyUseCron() {
        return new ArchCondition<>("name a zone when they use cron") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                JavaAnnotation<JavaMethod> scheduled = method.getAnnotationOfType(SCHEDULED);
                String cron = scheduled.get("cron").map(Object::toString).orElse("");
                String zone = scheduled.get("zone").map(Object::toString).orElse("");
                if (!cron.isEmpty() && zone.isEmpty()) {
                    events.add(SimpleConditionEvent.violated(method, method.getFullName() + " uses cron without a zone"));
                }
            }
        };
    }

    public static final ArchRule LOCKED_JOBS_RETURN_NO_PRIMITIVES = methods()
        .that().areAnnotatedWith(LOCKED)
        .should(returnVoidOrAnObject())
        .because("ShedLock returns null when another instance holds the lock, so a primitive return type fails every run")
        .allowEmptyShould(true);

    private static ArchCondition<JavaMethod> returnVoidOrAnObject() {
        return new ArchCondition<>("return void or an object type") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                var type = method.getRawReturnType();
                if (type.isPrimitive() && !type.getName().equals("void")) {
                    events.add(SimpleConditionEvent.violated(method,
                            method.getFullName() + " returns " + type.getName() + "; return " + type.getName() + "'s boxed type instead"));
                }
            }
        };
    }
}