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
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "retirar en ventanilla". La regla de fondos vive en Account; repetir la petición con la
// misma clave devuelve el resultado original y no descuenta otra vez. La cuenta queda bloqueada durante la
// transacción: ni el saldo ni el total retirado hoy cambian entre la comprobación y la escritura.
@Service
public class WithdrawUseCase {

    // El límite se cuenta por día del banco.
    private static final ZoneId BANK_ZONE = ZoneId.of("America/Guatemala");

    private final IAccountRepository accounts;
    private final IMovementRepository movements;
    private final IMovementQueryRepository movementQueries;
    private final IWithdrawalLimits limits;
    private final ApplicationEventPublisher events;

    public WithdrawUseCase(IAccountRepository accounts, IMovementRepository movements,
            IMovementQueryRepository movementQueries, IWithdrawalLimits limits,
            ApplicationEventPublisher events) {
        this.accounts = accounts;
        this.movements = movements;
        this.movementQueries = movementQueries;
        this.limits = limits;
        this.events = events;
    }

    @Transactional
    public WithdrawResult execute(WithdrawCommand command) {
        Account account = accounts.findByIdForUpdate(command.accountId()).orElseThrow(AccountNotFoundException::new);

        Optional<Movement> previous = movementQueries.findByIdempotencyKey(command.idempotencyKey());
        if (previous.isPresent()) {
            return replay(previous.get(), command, account);
        }

        Money amount = new Money(command.amount(), account.getCurrency());
        limits.dailyLimitFor(account.getCurrency()).requireWithin(withdrawnToday(account), amount);
        account.withdraw(amount);   // lanza InsufficientFundsException si no alcanza
        accounts.save(account);
        Movement movement = movements.save(
            Movement.withdrawal(account, amount, command.idempotencyKey(), Instant.now()));

        events.publishEvent(new MoneyWithdrawn(movement.getId(), account.getId(), account.getCustomerId(),
            amount.amount(), amount.currency().name(), movement.getOccurredAt()));
        return result(movement, account, false);
    }

    private Money withdrawnToday(Account account) {
        Instant startOfDay = LocalDate.now(BANK_ZONE).atStartOfDay(BANK_ZONE).toInstant();
        return new Money(movementQueries.totalWithdrawnSince(account.getId(), startOfDay), account.getCurrency());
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
