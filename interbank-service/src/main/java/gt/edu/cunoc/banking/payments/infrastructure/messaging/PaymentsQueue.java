package gt.edu.cunoc.banking.payments.infrastructure.messaging;

import gt.edu.cunoc.banking.payments.domain.PaymentOrder;
import gt.edu.cunoc.banking.payments.usecases.receive.core.ReceivePaymentOrderUseCase;
import gt.edu.cunoc.banking.shared.messaging.EventEnvelope;
import gt.edu.cunoc.banking.shared.messaging.EventEnvelopes;
import gt.edu.cunoc.banking.shared.messaging.IncomingEvents;
import gt.edu.cunoc.banking.shared.messaging.MessagingConfiguration;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Entrada del servicio: cuando accounts-service retiene fondos, aquí nace una orden de pago. Nadie lo coordina:
// cada servicio reacciona a los eventos del otro (coreografía).
@Configuration
class PaymentsQueue {

    static final String NAME = "interbank.payments";

    private final IncomingEvents incoming;
    private final EventEnvelopes envelopes;
    private final ReceivePaymentOrderUseCase receive;

    PaymentsQueue(IncomingEvents incoming, EventEnvelopes envelopes, ReceivePaymentOrderUseCase receive) {
        this.incoming = incoming;
        this.envelopes = envelopes;
        this.receive = receive;
    }

    @Bean
    static Declarables paymentsSubscription() {
        return MessagingConfiguration.subscription(NAME, "funds.held");
    }

    @RabbitListener(queues = NAME)
    void on(EventEnvelope event) {
        incoming.handle(NAME, event, () -> {
            FundsHeld held = envelopes.payloadOf(event, FundsHeld.class);
            receive.execute(new PaymentOrder(held.transferId(), held.bankCode(), held.targetAccount(),
                held.amount(), held.currency(), event.correlationId()));
        });
    }
}
