package gt.edu.cunoc.banking.accounts.infrastructure.messaging;

import gt.edu.cunoc.banking.accounts.usecases.settleinterbank.core.RecordBankAnswerUseCase;
import gt.edu.cunoc.banking.shared.messaging.EventEnvelope;
import gt.edu.cunoc.banking.shared.messaging.EventEnvelopes;
import gt.edu.cunoc.banking.shared.messaging.IncomingEvents;
import gt.edu.cunoc.banking.shared.messaging.MessagingConfiguration;
import java.util.UUID;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Respuestas de interbank-service a las transferencias a otro banco.
@Configuration
class BankAnswersQueue {

    static final String NAME = "accounts.bank-answers";

    // Los campos de TransferAccepted y TransferRejected que interesan aquí; en la primera, reason no viene.
    private record BankAnswer(UUID transferId, String reason) {
    }

    private final IncomingEvents incoming;
    private final EventEnvelopes envelopes;
    private final RecordBankAnswerUseCase recordAnswer;

    BankAnswersQueue(IncomingEvents incoming, EventEnvelopes envelopes, RecordBankAnswerUseCase recordAnswer) {
        this.incoming = incoming;
        this.envelopes = envelopes;
        this.recordAnswer = recordAnswer;
    }

    @Bean
    static Declarables bankAnswersSubscription() {
        return MessagingConfiguration.subscription(NAME, "transfer.accepted", "transfer.rejected");
    }

    @RabbitListener(queues = NAME)
    void on(EventEnvelope event) {
        incoming.handle(NAME, event, () -> {
            BankAnswer answer = envelopes.payloadOf(event, BankAnswer.class);
            recordAnswer.execute(answer.transferId(), event.eventType().equals("TransferAccepted"),
                answer.reason());
        });
    }
}
