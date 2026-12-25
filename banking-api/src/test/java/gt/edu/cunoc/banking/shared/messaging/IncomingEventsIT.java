package gt.edu.cunoc.banking.shared.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
class IncomingEventsIT {

    @Autowired
    private IncomingEvents incoming;

    @Autowired
    private JsonMapper json;

    @Test
    void theSameEventIsProcessedOncePerConsumer() {
        EventEnvelope event = event();
        AtomicInteger first = new AtomicInteger();
        AtomicInteger second = new AtomicInteger();

        incoming.handle("cola.uno", event, first::incrementAndGet);
        incoming.handle("cola.uno", event, first::incrementAndGet);   // entrega duplicada
        incoming.handle("cola.dos", event, second::incrementAndGet);  // otro consumidor sí lo procesa

        assertThat(first).hasValue(1);
        assertThat(second).hasValue(1);
    }

    // Si el efecto falla, la marca se deshace con él: el reintento lo vuelve a procesar.
    @Test
    void aFailedEventCanBeRetried() {
        EventEnvelope event = event();
        AtomicInteger done = new AtomicInteger();

        assertThatThrownBy(() -> incoming.handle("cola.uno", event, () -> {
            throw new IllegalStateException("fallo simulado");
        })).isInstanceOf(IllegalStateException.class);
        incoming.handle("cola.uno", event, done::incrementAndGet);

        assertThat(done).hasValue(1);
    }

    private EventEnvelope event() {
        return new EventEnvelope(UUID.randomUUID(), "MoneyDeposited", 1, Instant.now(), "traza", "cajero",
            json.createObjectNode());
    }
}
