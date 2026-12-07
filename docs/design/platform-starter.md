platform-starter/src/main/java/com/hofaabasics/platform/
├── PlatformAutoConfiguration.java   listed in META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
├── web/GlobalExceptionHandler.java   one error format for every service (Steps 1.5, 1.9)
├── web/CorrelationIdFilter.java      MDC + response header (Phase 4)
├── security/PlatformSecurityAutoConfiguration.java      token checks, roles, public paths (Phase 3)
├── http/RestClients.java             RestClient.Builder with timeouts and the correlation header (Phase 7)
├── kafka/CorrelationInterceptors.java producer and record interceptors (Phase 4); tenant header (Phase S1)
├── aop/                              @AuditedAction, @RequiresFeature and their aspects (Step 1.7)
├── web/CursorPage.java, Cursors.java one page shape and opaque cursors (Step 1.8)
├── data/                             base entity with audit columns, AuditorAware, soft delete (Steps 2.6–2.7); ConstraintErrors (Step 2.10)
├── flyway/                           one Flyway run per module schema (Step 1.11)
├── context/RequestContext.java       correlation, tenant and user IDs carried end to end (Step 12.8)
├── tenant/TenantContext.java         current tenant; a fixed default until Phase S1
├── crypto/SecretBox.java             encrypt and hash helpers, Tink (Step 3.5)
├── logging/LogRedaction.java         masks tokens, secrets and personal data (Step 12.7)
└── money/Money.java                  the only shared value type