package gt.edu.cunoc.banking.payments.usecases.send.core;

import gt.edu.cunoc.banking.payments.core.moduleapi.TransferAccepted;
import gt.edu.cunoc.banking.payments.core.moduleapi.TransferRejected;
import gt.edu.cunoc.banking.payments.core.port.out.IPaymentOrderRepository;
import gt.edu.cunoc.banking.payments.core.port.out.IReceivingBank;
import gt.edu.cunoc.banking.payments.domain.BankAnswer;
import gt.edu.cunoc.banking.payments.domain.PaymentOrder;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

// Paso 2: enviar cada orden pendiente y publicar la respuesta. Sin respuesta, la orden sigue pendiente y se
// vuelve a enviar con la misma referencia.
@Service
public class SendPaymentOrdersUseCase {

    private static final Logger log = LoggerFactory.getLogger(SendPaymentOrdersUseCase.class);

    private final IPaymentOrderRepository orders;
    private final IReceivingBank bank;
    private final ApplicationEventPublisher events;
    private final TransactionOperations transactions;

    SendPaymentOrdersUseCase(IPaymentOrderRepository orders, IReceivingBank bank, ApplicationEventPublisher events,
            TransactionOperations transactions) {
        this.orders = orders;
        this.bank = bank;
        this.events = events;
        this.transactions = transactions;
    }

    public void execute() {
        for (PaymentOrder order : orders.findPending()) {
            MDC.put("traceId", order.traceId());
            try {
                send(order);
            } finally {
                MDC.remove("traceId");
            }
        }
    }

    private void send(PaymentOrder order) {
        Optional<BankAnswer> answer = bank.send(order);   // fuera de la transacción
        answer.ifPresentOrElse(
            given -> transactions.executeWithoutResult(status -> publish(order, given)),
            () -> {
                orders.retryLater(order.transferId());
                log.warn("Orden {}: el banco {} no respondió, se enviará de nuevo", order.transferId(),
                    order.bankCode());
            });
    }

    private void publish(PaymentOrder order, BankAnswer answer) {
        if (!orders.answer(order.transferId(), answer)) {
            return;   // otra réplica ya la registró
        }
        events.publishEvent(answer.accepted()
            ? new TransferAccepted(order.transferId(), Instant.now())
            : new TransferRejected(order.transferId(), answer.reason(), Instant.now()));
    }
}
