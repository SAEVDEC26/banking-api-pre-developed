package gt.edu.cunoc.banking.accounts.usecases.requestinterbank.core;

import gt.edu.cunoc.banking.accounts.core.exception.AccountNotFoundException;
import gt.edu.cunoc.banking.accounts.core.exception.IdempotencyKeyReusedException;
import gt.edu.cunoc.banking.accounts.core.moduleapi.FundsHeld;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountRepository;
import gt.edu.cunoc.banking.accounts.core.port.out.IInterbankTransferRepository;
import gt.edu.cunoc.banking.accounts.domain.Account;
import gt.edu.cunoc.banking.accounts.domain.InterbankTransfer;
import gt.edu.cunoc.banking.accounts.domain.Money;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// SAGA, paso 1: retiene los fondos y publica FundsHeld. Todo en una transacción local; la respuesta del otro
// banco llega después, como evento.
@Service
public class RequestInterbankTransferUseCase {

    private static final Logger log = LoggerFactory.getLogger(RequestInterbankTransferUseCase.class);

    private final IAccountRepository accounts;
    private final IInterbankTransferRepository transfers;
    private final ApplicationEventPublisher events;

    RequestInterbankTransferUseCase(IAccountRepository accounts, IInterbankTransferRepository transfers,
            ApplicationEventPublisher events) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.events = events;
    }

    @Transactional
    public RequestInterbankTransferResult execute(RequestInterbankTransferCommand command) {
        Account account = accounts.findByIdForUpdate(command.sourceAccountId())
            .orElseThrow(AccountNotFoundException::new);
        Optional<InterbankTransfer> previous = transfers.findByIdempotencyKey(command.idempotencyKey());
        if (previous.isPresent()) {
            return replay(previous.get(), command);
        }
        Money amount = new Money(command.amount(), account.getCurrency());
        account.hold(amount);   // lanza InsufficientFundsException si no alcanza el disponible
        accounts.save(account);
        InterbankTransfer transfer = new InterbankTransfer(account, command.bankCode(), command.targetAccount(),
            amount, command.idempotencyKey(), Instant.now());
        transfers.add(transfer);
        events.publishEvent(new FundsHeld(transfer.getId(), account.getId(), account.getCustomerId(),
            transfer.getBankCode(), transfer.getTargetAccount(), amount.amount(), amount.currency().name(),
            transfer.getCreatedAt()));
        log.info("Transferencia {}: fondos retenidos en la cuenta {}", transfer.getId(), account.getId());
        return new RequestInterbankTransferResult(transfer, false);
    }

    private static RequestInterbankTransferResult replay(InterbankTransfer previous,
            RequestInterbankTransferCommand command) {
        if (!previous.matches(command.sourceAccountId(), command.bankCode(), command.targetAccount(),
                command.amount())) {
            throw new IdempotencyKeyReusedException();
        }
        return new RequestInterbankTransferResult(previous, true);
    }
}
