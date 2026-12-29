package gt.edu.cunoc.banking.shared.messaging;

import java.time.OffsetDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;
import tools.jackson.databind.json.JsonMapper;

// Envía a RabbitMQ los eventos pendientes, en orden, y los marca cuando el broker confirma que los recibió.
// Si el proceso cae entre la confirmación y la marca, se envían otra vez: por eso el consumidor es idempotente.
@Component
@EnableScheduling
@ConditionalOnProperty(name = "banking.messaging.enabled", matchIfMissing = true)
class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private record Pending(Long id, String envelope) {
    }

    private final JdbcClient jdbc;
    private final RabbitTemplate rabbit;
    private final JsonMapper json;
    private final TransactionOperations transactions;

    OutboxRelay(JdbcClient jdbc, RabbitTemplate rabbit, JsonMapper json, TransactionOperations transactions) {
        this.jdbc = jdbc;
        this.rabbit = rabbit;
        this.json = json;
        this.transactions = transactions;
    }

    @Scheduled(fixedDelayString = "${banking.outbox.interval:1s}")
    void send() {
        try {
            transactions.executeWithoutResult(status -> sendPending());
        } catch (AmqpException | TransientDataAccessException failure) {
            log.warn("Outbox: no se pudo enviar, se intentará de nuevo: {}", failure.getMessage());
        }
    }

    private void sendPending() {
        // FOR UPDATE: con varias réplicas, la segunda espera a que la primera termine y no repite el envío.
        List<Pending> pending = jdbc.sql("""
                SELECT id, envelope FROM outbox_events WHERE published_at IS NULL ORDER BY id LIMIT 50 FOR UPDATE
                """).query(Pending.class).list();
        if (pending.isEmpty()) {
            return;
        }
        rabbit.invoke(channel -> {
            for (Pending event : pending) {
                EventEnvelope envelope = json.readValue(event.envelope(), EventEnvelope.class);
                channel.convertAndSend(MessagingConfiguration.EXCHANGE, envelope.routingKey(), envelope);
            }
            channel.waitForConfirmsOrDie(5_000);   // sin la confirmación del broker, no se marcan
            return true;
        });
        jdbc.sql("UPDATE outbox_events SET published_at = :now WHERE id IN (:ids)")
            .param("now", OffsetDateTime.now()).param("ids", pending.stream().map(Pending::id).toList())
            .update();
        log.info("Outbox: {} evento(s) enviados", pending.size());
    }
}
