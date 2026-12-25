package gt.edu.cunoc.banking.shared.messaging;

import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;

// Paso común a todos los consumidores. RabbitMQ entrega "al menos una vez": el mismo evento puede llegar dos
// veces. Antes de procesarlo se anota su id; si ya estaba, se descarta. La anotación y el efecto van en la
// misma transacción: o quedan los dos, o ninguno y el reintento empieza de cero.
@Component
public class IncomingEvents {

    private static final Logger log = LoggerFactory.getLogger(IncomingEvents.class);

    private final JdbcClient jdbc;
    private final TransactionOperations transactions;

    IncomingEvents(JdbcClient jdbc, TransactionOperations transactions) {
        this.jdbc = jdbc;
        this.transactions = transactions;
    }

    public void handle(String consumer, EventEnvelope envelope, Runnable effect) {
        MDC.put("traceId", envelope.correlationId());
        try {
            transactions.executeWithoutResult(status -> {
                if (firstTime(consumer, envelope)) {
                    effect.run();
                    log.info("{}: procesado {} {}", consumer, envelope.eventType(), envelope.eventId());
                } else {
                    log.info("{}: duplicado, se descarta {} {}", consumer, envelope.eventType(), envelope.eventId());
                }
            });
        } finally {
            MDC.remove("traceId");
        }
    }

    // La llave primaria decide: si dos copias llegan a la vez, solo una inserta la fila.
    private boolean firstTime(String consumer, EventEnvelope envelope) {
        return jdbc.sql("""
                INSERT INTO processed_events (consumer, event_id, processed_at) VALUES (:consumer, :event, :now)
                ON CONFLICT DO NOTHING
                """)
            .param("consumer", consumer).param("event", envelope.eventId())
            .param("now", OffsetDateTime.now()).update() == 1;
    }
}
