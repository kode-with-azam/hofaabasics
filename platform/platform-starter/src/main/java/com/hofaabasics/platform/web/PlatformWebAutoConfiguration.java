package com.hofaabasics.platform.web;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class PlatformWebAutoConfiguration {

    /** Spring Boot's own Problem Details handler steps aside when this bean exists. */
    @Bean
    GlobalExceptionHandler globalExceptionHandler() { return new GlobalExceptionHandler(); }
}