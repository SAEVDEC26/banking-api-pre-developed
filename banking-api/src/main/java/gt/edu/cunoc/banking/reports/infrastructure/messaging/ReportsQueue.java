package gt.edu.cunoc.banking.reports.infrastructure.messaging;

import gt.edu.cunoc.banking.reports.core.event.DailyActivityListener;
import gt.edu.cunoc.banking.reports.core.event.MoneyOperation;
import gt.edu.cunoc.banking.shared.messaging.EventEnvelope;
import gt.edu.cunoc.banking.shared.messaging.EventEnvelopes;
import gt.edu.cunoc.banking.shared.messaging.IncomingEvents;
import gt.edu.cunoc.banking.shared.messaging.MessagingConfiguration;
import java.util.Map;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Cola del reporte: solo las operaciones que mueven dinero.
@Configuration
class ReportsQueue {

    static final String NAME = "banking-api.reports";

    private static final Map<String, String> OPERATIONS = Map.of(
        "MoneyDeposited", "DEPOSIT", "MoneyWithdrawn", "WITHDRAWAL", "TransferCompleted", "TRANSFER");

    private final IncomingEvents incoming;
    private final EventEnvelopes envelopes;
    private final DailyActivityListener activity;

    ReportsQueue(IncomingEvents incoming, EventEnvelopes envelopes, DailyActivityListener activity) {
        this.incoming = incoming;
        this.envelopes = envelopes;
        this.activity = activity;
    }

    @Bean
    static Declarables reportsSubscription() {
        return MessagingConfiguration.subscription(NAME, "money.*", "transfer.completed");
    }

    @RabbitListener(queues = NAME)
    void receive(EventEnvelope event) {
        String operation = OPERATIONS.get(event.eventType());
        if (operation != null) {
            incoming.handle(NAME, event,
                () -> activity.add(operation, envelopes.payloadOf(event, MoneyOperation.class)));
        }
    }
}
