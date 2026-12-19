package com.hofaabasics.insights;

import com.hofaabasics.platform.test.JobRules;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "com.hofaabasics.insights")
class JobRulesTest {
    @ArchTest static final ArchRule locked = JobRules.SCHEDULED_JOBS_ARE_LOCKED;
    @ArchTest static final ArchRule zoned = JobRules.CRON_JOBS_NAME_A_ZONE;
    @ArchTest static final ArchRule boxed = JobRules.LOCKED_JOBS_RETURN_NO_PRIMITIVES;
}