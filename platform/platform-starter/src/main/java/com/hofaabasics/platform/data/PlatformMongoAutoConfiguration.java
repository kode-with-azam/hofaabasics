package com.hofaabasics.platform.data;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

/** MongoDB documents get createdAt/By and updatedAt/By from the same auditor as JPA entities. */
@AutoConfiguration
@ConditionalOnClass(name = "org.springframework.data.mongodb.core.MongoTemplate")
@EnableMongoAuditing(auditorAwareRef = "auditor")
public class PlatformMongoAutoConfiguration {}