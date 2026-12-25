package gt.edu.cunoc.banking.accounts.usecases.withdraw.core;

import gt.edu.cunoc.banking.accounts.core.exception.AccountNotFoundException;
import gt.edu.cunoc.banking.accounts.core.exception.IdempotencyKeyReusedException;
import gt.edu.cunoc.banking.accounts.core.moduleapi.MoneyWithdrawn;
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

// Caso de uso "retirar en ventanilla". La regla de fondos vive en Account; repetir la petición con la
// misma clave devuelve el resultado original y no descuenta otra vez.
@Service
public class WithdrawUseCase {

    private final IAccountRepository accounts;
    private final IMovementRepository movements;
    private final IMovementQueryRepository movementQueries;
    private final ApplicationEventPublisher events;

    public WithdrawUseCase(IAccountRepository accounts, IMovementRepository movements,
            IMovementQueryRepository movementQueries, ApplicationEventPublisher events) {
        this.accounts = accounts;
        this.movements = movements;
        this.movementQueries = movementQueries;
        this.events = events;
    }

    @Transactional
    public WithdrawResult execute(WithdrawCommand command) {
        Account account = accounts.findById(command.accountId()).orElseThrow(AccountNotFoundException::new);

        Optional<Movement> previous = movementQueries.findByIdempotencyKey(command.idempotencyKey());
        if (previous.isPresent()) {
            return replay(previous.get(), command, account);
        }

        Money amount = new Money(command.amount(), account.getCurrency());
        account.withdraw(amount);   // lanza InsufficientFundsException si no alcanza
        accounts.save(account);
        Movement movement = movements.save(
            Movement.withdrawal(account, amount, command.idempotencyKey(), Instant.now()));

        events.publishEvent(new MoneyWithdrawn(movement.getId(), account.getId(), account.getCustomerId(),
            amount.amount(), amount.currency().name(), movement.getOccurredAt()));
        return result(movement, account, false);
    }

    private static WithdrawResult replay(Movement previous, WithdrawCommand command, Account account) {
        if (!previous.matches(command.accountId(), OperationType.WITHDRAWAL, command.amount())) {
            throw new IdempotencyKeyReusedException();
        }
        return result(previous, account, true);
    }

    private static WithdrawResult result(Movement movement, Account account, boolean replayed) {
        return new WithdrawResult(movement.getId(), account.getId(), movement.getAmount(),
            movement.getBalanceAfter(), account.getCurrency(), movement.getOccurredAt(), replayed);
    }
}
