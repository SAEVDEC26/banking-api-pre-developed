package gt.edu.cunoc.banking.shared.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import gt.edu.cunoc.banking.RabbitTestConfiguration;
import gt.edu.cunoc.banking.TestcontainersConfiguration;
import gt.edu.cunoc.banking.shared.events.DomainEvent;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

// Con PostgreSQL y RabbitMQ de verdad y el envío encendido.
@SpringBootTest(properties = "banking.messaging.enabled=true")
@Import({RabbitTestConfiguration.class, TestcontainersConfiguration.class})
class OutboxIT {

    record AccountTested(int number, Instant occurredAt) implements DomainEvent {
    }

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private TransactionOperations transactions;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private AmqpAdmin broker;

    @BeforeEach
    void listen() {
        broker.declareQueue(new Queue("prueba.outbox"));
        broker.declareBinding(new Binding("prueba.outbox", Binding.DestinationType.QUEUE,
            MessagingConfiguration.EXCHANGE, "account.tested", null));
        broker.purgeQueue("prueba.outbox");
    }

    @Test
    void sendsTheEventsInOrderAfterTheCommit() {
        transactions.executeWithoutResult(status -> {
            for (int i = 1; i <= 3; i++) {
                events.publishEvent(new AccountTested(i, Instant.now()));
            }
        });

        for (int i = 1; i <= 3; i++) {
            EventEnvelope received = (EventEnvelope) rabbit.receiveAndConvert("prueba.outbox", 10_000,
                new ParameterizedTypeReference<EventEnvelope>() { });
            assertThat(received).isNotNull();
            assertThat(received.payload().get("number").asInt()).isEqualTo(i);
        }
        await().untilAsserted(() -> assertThat(pending()).isZero());
    }

    // El evento y el cambio son una sola escritura: si la transacción se deshace, no hay nada que enviar.
    @Test
    void aRolledBackChangeSendsNothing() {
        transactions.executeWithoutResult(status -> {
            events.publishEvent(new AccountTested(99, Instant.now()));
            status.setRollbackOnly();
        });

        assertThat(jdbc.sql("SELECT COUNT(*) FROM outbox_events WHERE envelope LIKE '%\"number\":99%'")
            .query(Long.class).single()).isZero();
        assertThat(rabbit.receive("prueba.outbox", 2_000)).isNull();
    }

    private long pending() {
        return jdbc.sql("SELECT COUNT(*) FROM outbox_events WHERE published_at IS NULL").query(Long.class).single();
    }
}
