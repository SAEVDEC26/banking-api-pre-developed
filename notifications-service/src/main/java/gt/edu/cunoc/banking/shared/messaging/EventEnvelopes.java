package gt.edu.cunoc.banking.shared.messaging;

import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

// Lee el evento que viene dentro del sobre.
@Component
public class EventEnvelopes {

    private final JsonMapper json;

    EventEnvelopes(JsonMapper json) {
        this.json = json;
    }

    // Cada consumidor lee el evento con su propia clase, solo con los campos que usa.
    public <T> T payloadOf(EventEnvelope envelope, Class<T> type) {
        return json.treeToValue(envelope.payload(), type);
    }
}
