package gt.edu.cunoc.banking.shared.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

// Paso común a todos los consumidores: el traceId de la petición original vuelve a los logs, aunque el
// evento se procese en otro hilo, en otro servicio y más tarde.
@Component
public class IncomingEvents {

    private static final Logger log = LoggerFactory.getLogger(IncomingEvents.class);

    public void handle(String consumer, EventEnvelope envelope, Runnable effect) {
        MDC.put("traceId", envelope.correlationId());
        try {
            effect.run();
            log.info("{}: procesado {} {}", consumer, envelope.eventType(), envelope.eventId());
        } finally {
            MDC.remove("traceId");
        }
    }
}
