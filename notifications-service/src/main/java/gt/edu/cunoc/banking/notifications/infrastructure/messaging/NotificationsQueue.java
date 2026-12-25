package gt.edu.cunoc.banking.notifications.infrastructure.messaging;

import gt.edu.cunoc.banking.notifications.core.event.CustomerSnapshot;
import gt.edu.cunoc.banking.notifications.core.event.NotificationEvents;
import gt.edu.cunoc.banking.notifications.core.event.TransferCompleted;
import gt.edu.cunoc.banking.shared.messaging.EventEnvelope;
import gt.edu.cunoc.banking.shared.messaging.EventEnvelopes;
import gt.edu.cunoc.banking.shared.messaging.IncomingEvents;
import gt.edu.cunoc.banking.shared.messaging.MessagingConfiguration;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Entrada del servicio: su cola, los eventos a los que se suscribe y qué se hace con cada uno.
@Configuration
class NotificationsQueue {

    static final String NAME = "notifications.events";

    private final IncomingEvents incoming;
    private final EventEnvelopes envelopes;
    private final NotificationEvents events;

    NotificationsQueue(IncomingEvents incoming, EventEnvelopes envelopes, NotificationEvents events) {
        this.incoming = incoming;
        this.envelopes = envelopes;
        this.events = events;
    }

    @Bean
    static Declarables notificationsSubscription() {
        return MessagingConfiguration.subscription(NAME, "customer.*", "transfer.completed");
    }

    @RabbitListener(queues = NAME)
    void receive(EventEnvelope event) {
        incoming.handle(NAME, event, () -> {
            switch (event.eventType()) {
                case "CustomerRegistered" ->
                    events.customerRegistered(envelopes.payloadOf(event, CustomerSnapshot.class));
                case "CustomerUpdated" ->
                    events.customerUpdated(envelopes.payloadOf(event, CustomerSnapshot.class));
                case "TransferCompleted" ->
                    events.transferCompleted(envelopes.payloadOf(event, TransferCompleted.class));
                default -> { }   // un tipo nuevo de customer.* que a este servicio no le interesa
            }
        });
    }
}
