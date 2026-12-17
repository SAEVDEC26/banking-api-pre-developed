package gt.edu.cunoc.banking.accounts.usecases.transfer.core;

import gt.edu.cunoc.banking.accounts.core.moduleapi.TransferCompleted;
import gt.edu.cunoc.banking.accounts.core.exception.AccountNotFoundException;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountRepository;
import gt.edu.cunoc.banking.accounts.core.port.out.IMovementRepository;
import gt.edu.cunoc.banking.accounts.domain.Account;
import gt.edu.cunoc.banking.accounts.domain.Money;
import gt.edu.cunoc.banking.accounts.domain.Movement;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "transferir": orquesta; la regla de fondos vive en Account.
@Service
public class TransferUseCase {

    private static final Logger log = LoggerFactory.getLogger(TransferUseCase.class);

    private final IAccountRepository accounts;
    private final IMovementRepository movements;
    private final ApplicationEventPublisher events;

    public TransferUseCase(IAccountRepository accounts, IMovementRepository movements,
            ApplicationEventPublisher events) {
        this.accounts = accounts;
        this.movements = movements;
        this.events = events;
    }

    // Límite transaccional: si algo falla, no queda ningún cambio parcial.
    @Transactional
    public TransferResult execute(TransferCommand command) {
        Account source = find(command.sourceAccountId());
        Account target = find(command.targetAccountId());
        Money amount = new Money(command.amount());

        source.withdraw(amount);   // lanza InsufficientFundsException si no alcanza
        target.deposit(amount);

        UUID transferId = UUID.randomUUID();
        Instant now = Instant.now();
        Account debited = accounts.save(source);
        Account credited = accounts.save(target);
        movements.save(Movement.debit(transferId, source.getId(), amount.amount(), now));
        movements.save(Movement.credit(transferId, target.getId(), amount.amount(), now));
        // Se publica dentro de la transacción; los suscriptores lo reciben solo si se confirma.
        events.publishEvent(new TransferCompleted(source.getId(), target.getId(),
            source.getCustomerId(), amount.amount(), now));
        // Hecho de negocio en INFO, sin datos personales: ids y monto. El traceId lo agrega el MDC.
        log.info("Transferencia {} de la cuenta {} a la cuenta {} por {}", transferId, source.getId(),
            target.getId(), amount.amount());
        return new TransferResult(transferId, debited.getId(), debited.getBalance().amount(),
            credited.getId(), credited.getBalance().amount(), amount.amount(), now);
    }

    private Account find(Long id) {
        return accounts.findById(id).orElseThrow(AccountNotFoundException::new);
    }
}
