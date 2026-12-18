package com.hofaabasics.platform.events;

import static com.hofaabasics.platform.events.KafkaErrorHandlingAutoConfiguration.infrastructureDown;
import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.listener.ListenerExecutionFailedException;
import org.springframework.transaction.CannotCreateTransactionException;

class KafkaErrorHandlingAutoConfigurationTest {

    @Test
    void databaseDownInsideATransactionalListenerIsInfrastructure() {
        // the exact chain the Step 6.9 drill produced: Spring Kafka wrapper -> transaction -> Hikari timeout
        var hikari = new SQLTransientConnectionException("HikariPool-1 - Connection is not available, request timed out after 30000ms");
        var transaction = new CannotCreateTransactionException("Could not open JPA EntityManager for transaction", hikari);
        assertThat(infrastructureDown(new ListenerExecutionFailedException("Listener method threw exception", transaction))).isTrue();
    }

    @Test
    void aRefusedConnectionFromTheDriverIsInfrastructure() {
        assertThat(infrastructureDown(new RuntimeException(new SQLException("Connection to localhost:5432 refused", "08001")))).isTrue();
    }

    @Test
    void badDataAndBugsAreNotInfrastructure() {
        assertThat(infrastructureDown(new ListenerExecutionFailedException("x", new InvalidEventException("no lines")))).isFalse();
        assertThat(infrastructureDown(new NullPointerException())).isFalse();
        assertThat(infrastructureDown(new SQLException("duplicate key", "23505"))).isFalse();   // class 23 = constraint: a real error
    }
}