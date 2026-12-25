package gt.edu.cunoc.banking.shared.messaging;

import gt.edu.cunoc.banking.shared.events.DomainEvent;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

// Convierte entre el evento de Java y el sobre que viaja.
@Component
public class EventEnvelopes {

    private static final int VERSION = 1;   // sube solo si un cambio rompe a los consumidores

    private final JsonMapper json;

    EventEnvelopes(JsonMapper json) {
        this.json = json;
    }

    // Se llama en el hilo de la petición: por eso el usuario y el traceId están disponibles.
    EventEnvelope wrap(DomainEvent event) {
        return new EventEnvelope(UUID.randomUUID(), event.getClass().getSimpleName(), VERSION, event.occurredAt(),
            MDC.get("traceId"), currentUser(), json.valueToTree(event));
    }

    // Cada consumidor lee el evento con su propia clase, solo con los campos que usa.
    public <T> T payloadOf(EventEnvelope envelope, Class<T> type) {
        return json.treeToValue(envelope.payload(), type);
    }

    private static String currentUser() {
        Authentication caller = SecurityContextHolder.getContext().getAuthentication();
        if (caller == null) {
            return "sistema";   // una tarea programada o un consumidor, no una petición
        }
        return caller instanceof AnonymousAuthenticationToken ? "anónimo" : caller.getName();
    }
}
