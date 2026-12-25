package gt.edu.cunoc.banking.accounts.usecases.deposit.core;

import gt.edu.cunoc.banking.accounts.core.exception.AccountNotFoundException;
import gt.edu.cunoc.banking.accounts.core.exception.IdempotencyKeyReusedException;
import gt.edu.cunoc.banking.accounts.core.moduleapi.MoneyDeposited;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountRepository;
import gt.edu.cunoc.banking.accounts.core.port.out.IMovementQueryRepository;
import gt.edu.cunoc.banking.accounts.core.port.out.IMovementRepository;
import gt.edu.cunoc.banking.accounts.domain.Account;
import gt.edu.cunoc.banking.accounts.domain.Money;
import gt.edu.cunoc.banking.accounts.domain.Movement;
import gt.edu.cunoc.banking.accounts.domain.OperationType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "depositar en ventanilla". Repetir la petición con la misma clave devuelve el resultado
// original: el cliente puede reintentar si no recibió la respuesta.
@Service
public class DepositUseCase {

    private final IAccountRepository accounts;
    private final IMovementRepository movements;
    private final IMovementQueryRepository movementQueries;
    private final ApplicationEventPublisher events;

    public DepositUseCase(IAccountRepository accounts, IMovementRepository movements,
            IMovementQueryRepository movementQueries, ApplicationEventPublisher events) {
        this.accounts = accounts;
        this.movements = movements;
        this.movementQueries = movementQueries;
        this.events = events;
    }

    @Transactional
    public DepositResult execute(DepositCommand command) {
        Account account = accounts.findByIdForUpdate(command.accountId()).orElseThrow(AccountNotFoundException::new);

        Optional<Movement> previous = movementQueries.findByIdempotencyKey(command.idempotencyKey());
        if (previous.isPresent()) {
            return replay(previous.get(), command, account);
        }

        Money amount = new Money(command.amount(), account.getCurrency());
        account.deposit(amount);
        accounts.save(account);
        Movement movement = movements.save(
            Movement.deposit(account, amount, command.idempotencyKey(), Instant.now()));

        events.publishEvent(new MoneyDeposited(movement.getId(), account.getId(), account.getCustomerId(),
            amount.amount(), amount.currency().name(), movement.getOccurredAt()));
        return result(movement, account, false);
    }

    private static DepositResult replay(Movement previous, DepositCommand command, Account account) {
        if (!previous.matches(command.accountId(), OperationType.DEPOSIT, command.amount())) {
            throw new IdempotencyKeyReusedException();
        }
        return result(previous, account, true);
    }

    private static DepositResult result(Movement movement, Account account, boolean replayed) {
        return new DepositResult(movement.getId(), account.getId(), movement.getAmount(),
            movement.getBalanceAfter(), account.getCurrency(), movement.getOccurredAt(), replayed);
    }
}
