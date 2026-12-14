package com.hofaabasics.platform.web;

import com.hofaabasics.platform.aop.FeatureNotInPlan;
import com.hofaabasics.platform.error.DomainException;
import com.hofaabasics.platform.error.ErrorKind;
import com.hofaabasics.platform.error.ConstraintErrors;

import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * The only @RestControllerAdvice in the project (Step 1.9). Every error leaves as Problem Details with a stable
 * "code" and, when known, the "correlationId". 4xx are logged at INFO without a stack trace; 5xx once at ERROR.
 */
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
@Slf4j
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private final ConstraintErrors constraintErrors;
    private static final String RETRY_AFTER_SECONDS = "5";

    public GlobalExceptionHandler(ConstraintErrors constraintErrors) {
        this.constraintErrors = constraintErrors;
    }

    @ExceptionHandler(DomainException.class)
    ResponseEntity<ProblemDetail> domain(DomainException e) {
        HttpStatus status = statusOf(e.kind());
        var response = ResponseEntity.status(status);
        if (e.kind() == ErrorKind.UNAVAILABLE) {                         // a dependency is down: tell the client when to retry
            log.warn("{}: {}", e.code(), e.getMessage());
            response.header(HttpHeaders.RETRY_AFTER, RETRY_AFTER_SECONDS);
        } else {
            log.info("{}: {}", e.code(), e.getMessage());               // the client's problem: INFO, no stack trace
        }
        return response.body(problem(status, e.code(), e.getMessage(), e.details()));
    }

    @ExceptionHandler(InvalidCursor.class)
    ProblemDetail invalidCursor(InvalidCursor e) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_CURSOR", "The cursor is not valid; start again from the first page", Map.of());
    }

    @ExceptionHandler(FeatureNotInPlan.class)
    ProblemDetail featureNotInPlan(FeatureNotInPlan e) {
        return problem(HttpStatus.FORBIDDEN, "FEATURE_NOT_IN_PLAN", "Your plan does not include this feature", Map.of("feature", e.feature()));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)   // JPA and MongoDB both throw a subclass
    ProblemDetail lostUpdate(OptimisticLockingFailureException e) {
        return problem(HttpStatus.CONFLICT, "CONCURRENT_UPDATE", "Someone else changed this; reload and try again", Map.of());
    }

    @ExceptionHandler(AccessDeniedException.class)               // @PreAuthorize inside a controller lands here
    ProblemDetail denied(AccessDeniedException e) {
        return problem(HttpStatus.FORBIDDEN, "FORBIDDEN", "You are not allowed to do this", Map.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)     // Step 2.10: a named constraint becomes a named code
    ProblemDetail integrity(DataIntegrityViolationException e) {  // MongoDB's DuplicateKeyException is a subclass, so it lands here too
        String code = constraintErrors.codeFor(e);
        log.info("{}: constraint {}", code, constraintErrors.constraintName(e).orElse("unknown"));   // the name stays in the log
        return problem(HttpStatus.CONFLICT, code, "This conflicts with existing data", Map.of());
    }

    @ExceptionHandler(ResourceAccessException.class)             // a downstream call failed; Phase 7 adds circuit breaker and bulkhead
    ResponseEntity<ProblemDetail> unavailable(ResourceAccessException e) {
        log.warn("dependency unavailable: {}", e.getMessage());
        
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).header(HttpHeaders.RETRY_AFTER, RETRY_AFTER_SECONDS)
            .body(problem(HttpStatus.SERVICE_UNAVAILABLE, "DEPENDENCY_UNAVAILABLE", "Please try again in a moment", Map.of()));
    }

    @ExceptionHandler(Exception.class)                           // the catch-all: never leak details
    ProblemDetail unexpected(Exception e) {
        log.error("unhandled exception", e);                     // the only place a 5xx is logged with its stack trace
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Something went wrong. Quote the reference if you contact support.", Map.of());
    }

    /** Spring's built-in 400/404/405/406/413/415 responses get our "code" and "correlationId" too. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        // Spring passes body == null here and builds the ProblemDetail inside super, so decorate what super returns
        ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, status, request);
        if (response != null && response.getBody() instanceof ProblemDetail pd) {
            pd.setProperty("code", codeFor(status));
            addCorrelationId(pd);
        }
        log.info("{} {}", status.value(), ex.getClass().getSimpleName());   // the class only: messages can echo user input
        return response;
    }

    /** A @Valid request body failed: 400 VALIDATION_FAILED with every field error at once. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
                                                                    HttpStatusCode status, WebRequest request) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Some fields are not valid", Map.of());
        pd.setProperty("fieldErrors", FieldErrors.from(ex.getBindingResult()));
        return ResponseEntity.badRequest().body(pd);
    }
    
    /** @Validated query parameters or path variables failed: same shape. */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex, HttpHeaders headers,
                                                                            HttpStatusCode status, WebRequest request) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Some parameters are not valid", Map.of());
        pd.setProperty("fieldErrors", FieldErrors.from(ex));
        return ResponseEntity.badRequest().body(pd);
    }
    
    static HttpStatus statusOf(ErrorKind kind) {
        return switch (kind) {
            case INVALID -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case UNPROCESSABLE -> HttpStatus.UNPROCESSABLE_CONTENT;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
    }

    static String codeFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "MALFORMED_REQUEST";
            case 404 -> "NOT_FOUND";
            case 405 -> "METHOD_NOT_ALLOWED";
            case 406 -> "NOT_ACCEPTABLE";
            case 413 -> "PAYLOAD_TOO_LARGE";
            case 415 -> "UNSUPPORTED_MEDIA_TYPE";
            default -> status.is5xxServerError() ? "INTERNAL_ERROR" : "REQUEST_REJECTED";
        };
    }

    static ProblemDetail problem(HttpStatus status, String code, String detail, Map<String, Object> details) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(status.getReasonPhrase());
        pd.setProperty("code", code);
        details.forEach(pd::setProperty);
        addCorrelationId(pd);
        return pd;
    }

    private static void addCorrelationId(ProblemDetail pd) {
        String id = MDC.get("correlationId");   // set for every request from Phase 4 on
        if (id != null) pd.setProperty("correlationId", id);
    }
}