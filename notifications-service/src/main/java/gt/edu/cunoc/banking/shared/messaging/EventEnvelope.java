package gt.edu.cunoc.banking.shared.messaging;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

// Lo que viaja por RabbitMQ: los mismos datos para cualquier evento y, dentro, el evento en JSON.
// eventId identifica al evento (no al envío); correlationId es el traceId de la petición que lo originó.
public record EventEnvelope(UUID eventId, String eventType, int version, Instant occurredAt,
        String correlationId, String actor, JsonNode payload) {

    // CustomerRegistered -> customer.registered. Cada cola se suscribe por patrón: customer.*, money.*, #
    public String routingKey() {
        return eventType.replaceAll("(?<=[a-z])(?=[A-Z])", ".").toLowerCase(Locale.ROOT);
    }
}
