package com.hofaabasics.platform.events;

import java.time.Duration;
import java.sql.SQLException;
import java.sql.SQLRecoverableException;
import java.sql.SQLTransientConnectionException;

import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.util.backoff.ExponentialBackOff;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import tools.jackson.core.JacksonException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Step 6.9: one error policy for every Kafka listener.
 * Bad data -> <topic>.dlq at once. Database down -> retry until it is back. Anything else -> 3 retries, then <topic>.dlq.
 */
@AutoConfiguration
@ConditionalOnClass(KafkaTemplate.class)
public class KafkaErrorHandlingAutoConfiguration {

    private static final Logger log = LoggerFactory.getLogger(KafkaErrorHandlingAutoConfiguration.class);

    @Bean
    @ConditionalOnMissingBean(CommonErrorHandler.class)     // a service can still define its own
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> template,
                                          @Value("${hofaa.kafka.retry.initial-interval:1s}") Duration initialInterval,
                                          @Value("${hofaa.kafka.retry.max-retries:3}") int maxRetries) {
        // -1 = no fixed partition: the record's key picks it, so one order's dead letters stay together
        var recoverer = new DeadLetterPublishingRecoverer(template,
            (record, ex) -> new TopicPartition(record.topic() + ".dlq", -1));
        var unknownError = new ExponentialBackOffWithMaxRetries(maxRetries);      // 3 retries: 1 s, 2 s, 4 s
        unknownError.setInitialInterval(initialInterval.toMillis());
        unknownError.setMultiplier(2.0);
        ConsumerRecordRecoverer giveUp = (record, ex) -> {
            log.error("Giving up on {}-{}@{} after its retries; sending it to {}.dlq: {}",
                    record.topic(), record.partition(), record.offset(), record.topic(), cause(ex));
            recoverer.accept(record, ex);                                          // then the dead letter, as before
        };
        var handler = new DefaultErrorHandler(giveUp, unknownError);
        handler.addNotRetryableExceptions(JacksonException.class, InvalidEventException.class);   // bad data: straight to the DLQ
        handler.setBackOffFunction((record, ex) -> infrastructureDown(ex) ? untilItIsBack() : null);  // null = use the default above
        handler.setRetryListeners((record, ex, attempt) -> log.warn("Attempt {} failed for {}-{}@{}: {}",
                attempt, record.topic(), record.partition(), record.offset(), cause(ex)));
        return handler;
    }

    /** The database (or another resource) is unreachable: every event would fail the same way, so wait instead of dead-lettering. */
    static boolean infrastructureDown(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            if (t instanceof DataAccessResourceFailureException          // Spring: CannotGetJdbcConnectionException and friends
                    || t instanceof TransientDataAccessException
                    || t instanceof CannotCreateTransactionException      // @Transactional could not even open a transaction
                    || t instanceof SQLTransientConnectionException       // Hikari: no connection within its timeout
                    || t instanceof SQLRecoverableException
                    || (t instanceof SQLException sql && sql.getSQLState() != null
                        && sql.getSQLState().startsWith("08"))) {           // SQL standard class 08 = "connection exception"
                return true;
            }
        }
        return false;
    }

    @Bean
    @ConditionalOnMissingBean
    DlqReplayEndpoint dlqReplayEndpoint(ConsumerFactory<String, String> consumers, KafkaTemplate<Object, Object> kafka) {
        return new DlqReplayEndpoint(consumers, kafka);
    }

    private static ExponentialBackOff untilItIsBack() {
        var backOff = new ExponentialBackOff(1_000, 2.0);
        backOff.setMaxInterval(60_000);       // stays well under max.poll.interval.ms (5 min), so the consumer keeps its partitions
        return backOff;                       // no max elapsed time: retries until the database answers again
    }

    /** The innermost cause in one line, e.g. "HttpServerErrorException: 503 Service Unavailable"; capped so a log line stays a line. */
    private static String cause(Throwable ex) {
        Throwable root = NestedExceptionUtils.getMostSpecificCause(ex);
        String text = root.getClass().getSimpleName() + ": " + root.getMessage();
        return text.length() > 300 ? text.substring(0, 300) + "…" : text;
    }
}