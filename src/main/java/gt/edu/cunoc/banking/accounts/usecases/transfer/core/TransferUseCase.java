package gt.edu.cunoc.banking.accounts.usecases.transfer.core;

import gt.edu.cunoc.banking.accounts.core.exception.AccountNotFoundException;
import gt.edu.cunoc.banking.accounts.core.moduleapi.TransferCompleted;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountRepository;
import gt.edu.cunoc.banking.accounts.core.port.out.IMovementRepository;
import gt.edu.cunoc.banking.accounts.domain.Account;
import gt.edu.cunoc.banking.accounts.domain.ExchangeRate;
import gt.edu.cunoc.banking.accounts.domain.Money;
import gt.edu.cunoc.banking.accounts.domain.Movement;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

// Caso de uso "transferir": orquesta; la regla de fondos vive en Account y la conversión en ExchangeRate.
@Service
public class TransferUseCase {

    private static final Logger log = LoggerFactory.getLogger(TransferUseCase.class);

    private final IAccountRepository accounts;
    private final IMovementRepository movements;
    private final IExchangeRateProvider exchangeRates;
    private final ApplicationEventPublisher events;
    private final TransactionOperations transactions;

    public TransferUseCase(IAccountRepository accounts, IMovementRepository movements,
            IExchangeRateProvider exchangeRates, ApplicationEventPublisher events,
            TransactionOperations transactions) {
        this.accounts = accounts;
        this.movements = movements;
        this.exchangeRates = exchangeRates;
        this.events = events;
        this.transactions = transactions;
    }

    // Dos fases: la consulta HTTP del tipo de cambio va ANTES y FUERA de la transacción, para no retener
    // una conexión de la base mientras se espera a otro servicio. Después, la escritura es atómica:
    // si algo falla, no queda ningún cambio parcial.
    public TransferResult execute(TransferCommand command) {
        Optional<ExchangeRate> rate = exchangeRateFor(command);
        return transactions.execute(status -> transfer(command, rate));
    }

    // La moneda de una cuenta no cambia, así que leerla fuera de la transacción es seguro.
    private Optional<ExchangeRate> exchangeRateFor(TransferCommand command) {
        Account source = find(command.sourceAccountId());
        Account target = find(command.targetAccountId());
        if (source.getCurrency() == target.getCurrency()) {
            return Optional.empty();
        }
        return Optional.of(exchangeRates.currentRate(source.getCurrency(), target.getCurrency()));
    }

    private TransferResult transfer(TransferCommand command, Optional<ExchangeRate> rate) {
        // Saldos frescos y bloqueados, siempre en orden de id (ver IAccountRepository.findByIdForUpdate).
        boolean sourceFirst = command.sourceAccountId() < command.targetAccountId();
        Account first = lock(sourceFirst ? command.sourceAccountId() : command.targetAccountId());
        Account second = lock(sourceFirst ? command.targetAccountId() : command.sourceAccountId());
        Account source = sourceFirst ? first : second;
        Account target = sourceFirst ? second : first;
        Money debited = new Money(command.amount(), source.getCurrency());
        Money credited = rate.map(r -> r.convert(debited)).orElse(debited);
        BigDecimal appliedRate = rate.map(ExchangeRate::rate).orElse(null);

        source.withdraw(debited);   // lanza InsufficientFundsException si no alcanza
        target.deposit(credited);

        UUID transferId = UUID.randomUUID();
        Instant now = Instant.now();
        Account savedSource = accounts.save(source);
        Account savedTarget = accounts.save(target);
        movements.save(Movement.transferDebit(transferId, source, debited, appliedRate, now));
        movements.save(Movement.transferCredit(transferId, target, credited, appliedRate, now));
        // Se publica dentro de la transacción; los suscriptores lo reciben solo si se confirma.
        events.publishEvent(new TransferCompleted(source.getId(), target.getId(),
            source.getCustomerId(), debited.amount(), debited.currency().name(), now));
        // Hecho de negocio en INFO, sin datos personales: ids, montos y tasa. El traceId lo agrega el MDC.
        log.info("Transferencia {} de la cuenta {} a la cuenta {}: {} {} -> {} {} (tasa {})", transferId,
            source.getId(), target.getId(), debited.amount(), debited.currency(), credited.amount(),
            credited.currency(), appliedRate);
        return new TransferResult(transferId, savedSource.getId(), savedSource.getBalance().amount(),
            savedTarget.getId(), savedTarget.getBalance().amount(), debited.amount(), debited.currency(),
            credited.amount(), credited.currency(), appliedRate, now);
    }

    private Account lock(Long id) {
        return accounts.findByIdForUpdate(id).orElseThrow(AccountNotFoundException::new);
    }

    private Account find(Long id) {
        return accounts.findById(id).orElseThrow(AccountNotFoundException::new);
    }
}
