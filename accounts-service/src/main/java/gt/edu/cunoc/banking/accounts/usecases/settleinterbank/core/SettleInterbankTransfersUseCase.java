package gt.edu.cunoc.banking.accounts.usecases.settleinterbank.core;

import gt.edu.cunoc.banking.accounts.core.exception.AccountNotFoundException;
import gt.edu.cunoc.banking.accounts.core.exception.InterbankTransferNotFoundException;
import gt.edu.cunoc.banking.accounts.core.moduleapi.InterbankTransferCancelled;
import gt.edu.cunoc.banking.accounts.core.moduleapi.InterbankTransferCompleted;
import gt.edu.cunoc.banking.accounts.core.moduleapi.InterbankTransferUnderReview;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountRepository;
import gt.edu.cunoc.banking.accounts.core.port.out.IInterbankTransferRepository;
import gt.edu.cunoc.banking.accounts.core.port.out.IInterbankTransferRepository.PendingTransfer;
import gt.edu.cunoc.banking.accounts.core.port.out.IMovementRepository;
import gt.edu.cunoc.banking.accounts.domain.Account;
import gt.edu.cunoc.banking.accounts.domain.InterbankTransfer;
import gt.edu.cunoc.banking.accounts.domain.Movement;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

// SAGA, paso final. Aceptada: descuenta lo retenido. Rechazada: compensa, es decir, lo libera. Cada una va en
// su transacción; si falla, se reintenta en la siguiente vuelta y a la quinta pasa a revisión.
@Service
public class SettleInterbankTransfersUseCase {

    private static final Logger log = LoggerFactory.getLogger(SettleInterbankTransfersUseCase.class);

    private final IAccountRepository accounts;
    private final IMovementRepository movements;
    private final IInterbankTransferRepository transfers;
    private final ApplicationEventPublisher events;
    private final TransactionOperations transactions;

    SettleInterbankTransfersUseCase(IAccountRepository accounts, IMovementRepository movements,
            IInterbankTransferRepository transfers, ApplicationEventPublisher events,
            TransactionOperations transactions) {
        this.accounts = accounts;
        this.movements = movements;
        this.transfers = transfers;
        this.events = events;
        this.transactions = transactions;
    }

    // answerTimeout: cuánto se espera al otro banco antes de pedir una revisión.
    public void execute(Duration answerTimeout) {
        transfers.findAnswered().forEach(pending -> traced(pending, () -> {
            try {
                transactions.executeWithoutResult(status -> settle(pending.id()));
            } catch (RuntimeException failure) {
                log.warn("Transferencia {}: falló el último paso: {}", pending.id(), failure.getMessage());
                transactions.executeWithoutResult(status -> stepFailed(pending.id()));
            }
        }));
        transfers.findUnansweredSince(Instant.now().minus(answerTimeout)).forEach(pending ->
            traced(pending, () -> transactions.executeWithoutResult(status -> unanswered(pending.id()))));
    }

    private void settle(UUID id) {
        InterbankTransfer transfer = lock(id);
        Account account = accounts.findByIdForUpdate(transfer.getAccountId())
            .orElseThrow(AccountNotFoundException::new);
        Instant now = Instant.now();
        if (transfer.completed(now)) {
            account.confirmHold(transfer.getAmount());
            movements.save(Movement.transferDebit(id, account, transfer.getAmount(), null, now));
            events.publishEvent(new InterbankTransferCompleted(id, account.getId(), account.getCustomerId(),
                transfer.getAmount().amount(), transfer.getAmount().currency().name(), now));
        } else if (transfer.cancelled(now)) {
            account.releaseHold(transfer.getAmount());
            events.publishEvent(new InterbankTransferCancelled(id, account.getId(), account.getCustomerId(),
                transfer.getAmount().amount(), transfer.getAmount().currency().name(), transfer.getReason(), now));
        } else {
            return;   // otra réplica ya la terminó
        }
        accounts.save(account);
        transfers.update(transfer);
        log.info("Transferencia {}: {}", id, transfer.getStatus());
    }

    private void stepFailed(UUID id) {
        InterbankTransfer transfer = lock(id);
        boolean review = transfer.stepFailed(Instant.now());
        transfers.update(transfer);
        if (review) {
            publishReview(transfer);
        }
    }

    private void unanswered(UUID id) {
        InterbankTransfer transfer = lock(id);
        if (transfer.unanswered(Instant.now())) {
            transfers.update(transfer);
            publishReview(transfer);
        }
    }

    private void publishReview(InterbankTransfer transfer) {
        log.warn("Transferencia {}: necesita revisión", transfer.getId());
        events.publishEvent(new InterbankTransferUnderReview(transfer.getId(), transfer.getAccountId(),
            transfer.getReason(), transfer.getUpdatedAt()));
    }

    private InterbankTransfer lock(UUID id) {
        return transfers.findByIdForUpdate(id).orElseThrow(InterbankTransferNotFoundException::new);
    }

    private static void traced(PendingTransfer pending, Runnable step) {
        MDC.put("traceId", pending.traceId());
        try {
            step.run();
        } finally {
            MDC.remove("traceId");
        }
    }
}
