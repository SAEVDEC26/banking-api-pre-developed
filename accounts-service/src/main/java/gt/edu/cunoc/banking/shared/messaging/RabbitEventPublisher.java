package gt.edu.cunoc.banking.shared.messaging;

import gt.edu.cunoc.banking.shared.events.DomainEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

// Publica en RabbitMQ todo evento de negocio, después del commit. Los casos de uso no cambian: siguen
// publicando con ApplicationEventPublisher.
// Límite: si el broker no responde o el proceso cae justo después del commit, el evento se pierde.
@Component
@ConditionalOnProperty(name = "banking.messaging.enabled", matchIfMissing = true)
class RabbitEventPublisher {

    private final RabbitTemplate rabbit;
    private final EventEnvelopes envelopes;

    RabbitEventPublisher(RabbitTemplate rabbit, EventEnvelopes envelopes) {
        this.rabbit = rabbit;
        this.envelopes = envelopes;
    }

    @TransactionalEventListener
    void on(DomainEvent event) {
        EventEnvelope envelope = envelopes.wrap(event);
        rabbit.convertAndSend(MessagingConfiguration.EXCHANGE, envelope.routingKey(), envelope);
    }
}
