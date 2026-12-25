package gt.edu.cunoc.banking.audit.infrastructure.messaging;

import gt.edu.cunoc.banking.audit.core.event.AuditListener;
import gt.edu.cunoc.banking.shared.messaging.EventEnvelope;
import gt.edu.cunoc.banking.shared.messaging.IncomingEvents;
import gt.edu.cunoc.banking.shared.messaging.MessagingConfiguration;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Cola de la bitácora: # recibe todos los eventos.
@Configuration
class AuditQueue {

    static final String NAME = "banking-api.audit";

    private final IncomingEvents incoming;
    private final AuditListener audit;

    AuditQueue(IncomingEvents incoming, AuditListener audit) {
        this.incoming = incoming;
        this.audit = audit;
    }

    @Bean
    static Declarables auditSubscription() {
        return MessagingConfiguration.subscription(NAME, "#");
    }

    @RabbitListener(queues = NAME)
    void receive(EventEnvelope event) {
        incoming.handle(NAME, event, () -> audit.on(event));
    }
}
