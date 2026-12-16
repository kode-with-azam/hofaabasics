package com.hofaabasics.platform.web;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;

import com.hofaabasics.platform.error.ConstraintCodes;
import com.hofaabasics.platform.error.ConstraintErrors;

@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class PlatformWebAutoConfiguration {

    /** Spring Boot's own Problem Details handler steps aside when this bean exists. */
    @Bean
    GlobalExceptionHandler globalExceptionHandler(ConstraintErrors constraintErrors) {   // Spring passes the bean defined below
        return new GlobalExceptionHandler(constraintErrors);
    }

    // Collects every module's ConstraintCodes bean into one lookup
    @Bean
    ConstraintErrors constraintErrors(ObjectProvider<ConstraintCodes> codes) {
        return new ConstraintErrors(codes.orderedStream().toList());
    }

    @Bean
    CorrelationIdFilter correlationIdFilter() {
        return new CorrelationIdFilter();      // Spring Boot registers any Filter bean; getOrder() puts it first
    }
}