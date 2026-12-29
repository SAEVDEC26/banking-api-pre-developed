package gt.edu.cunoc.banking.shared.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import gt.edu.cunoc.banking.shared.events.DomainEvent;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

// Sin RabbitMQ: la operación termina bien y el evento queda pendiente en la base.
@SpringBootTest(properties = {"banking.messaging.enabled=true", "spring.rabbitmq.host=127.0.0.1",
    "spring.rabbitmq.port=1", "spring.rabbitmq.listener.simple.auto-startup=false"})
class OutboxWithoutBrokerIT {

    record AccountTested(int number, Instant occurredAt) implements DomainEvent {
    }

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private TransactionOperations transactions;

    @Autowired
    private OutboxRelay relay;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void keepsTheEventUntilTheBrokerReturns() {
        transactions.executeWithoutResult(status -> events.publishEvent(new AccountTested(7, Instant.now())));

        relay.send();   // no lanza: el fallo se registra y se reintenta en la siguiente vuelta

        assertThat(jdbc.sql("""
                SELECT COUNT(*) FROM outbox_events WHERE published_at IS NULL AND event_type = 'AccountTested'
                """)
            .query(Long.class).single()).isEqualTo(1);
    }
}
