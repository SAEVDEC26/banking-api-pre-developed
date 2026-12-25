package gt.edu.cunoc.banking.shared.messaging;

import gt.edu.cunoc.banking.shared.events.DomainEvent;
import java.time.OffsetDateTime;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

// Guarda cada evento en outbox_events, dentro de la transacción del caso de uso: o se guardan el cambio y su
// evento, o ninguno. Los casos de uso no cambian: siguen publicando con ApplicationEventPublisher.
@Component
class OutboxWriter {

    private final JdbcClient jdbc;
    private final EventEnvelopes envelopes;
    private final JsonMapper json;

    OutboxWriter(JdbcClient jdbc, EventEnvelopes envelopes, JsonMapper json) {
        this.jdbc = jdbc;
        this.envelopes = envelopes;
        this.json = json;
    }

    // @EventListener y no @TransactionalEventListener: se ejecuta antes del commit, en la misma transacción.
    @EventListener
    void on(DomainEvent event) {
        EventEnvelope envelope = envelopes.wrap(event);
        jdbc.sql("""
                INSERT INTO outbox_events (event_id, event_type, envelope, created_at)
                VALUES (:id, :type, :envelope, :now)
                """)
            .param("id", envelope.eventId()).param("type", envelope.eventType())
            .param("envelope", json.writeValueAsString(envelope)).param("now", OffsetDateTime.now())
            .update();
    }
}
