package gt.edu.cunoc.banking.accounts.usecases.transfer.core;

import gt.edu.cunoc.banking.accounts.core.exception.AccountNotFoundException;
import gt.edu.cunoc.banking.accounts.core.exception.InsufficientFundsException;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountRepository;
import gt.edu.cunoc.banking.accounts.core.port.out.IMovementRepository;
import gt.edu.cunoc.banking.accounts.domain.Account;
import gt.edu.cunoc.banking.accounts.domain.Movement;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "transferir": dos saldos y dos movimientos en una sola transacción.
@Service
public class TransferUseCase {

    private final IAccountRepository accounts;
    private final IMovementRepository movements;

    public TransferUseCase(IAccountRepository accounts, IMovementRepository movements) {
        this.accounts = accounts;
        this.movements = movements;
    }

    // Límite transaccional: si algo falla, no queda ningún cambio parcial.
    @Transactional
    public TransferResult execute(TransferCommand command) {
        Account source = find(command.sourceAccountId());
        Account target = find(command.targetAccountId());
        BigDecimal amount = command.amount();
        if (source.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException();
        }
        UUID transferId = UUID.randomUUID();
        Instant now = Instant.now();
        Account debited = accounts.save(source.withBalance(source.getBalance().subtract(amount)));
        Account credited = accounts.save(target.withBalance(target.getBalance().add(amount)));
        movements.save(Movement.debit(transferId, source.getId(), amount, now));
        movements.save(Movement.credit(transferId, target.getId(), amount, now));
        return new TransferResult(transferId, debited.getId(), debited.getBalance(),
            credited.getId(), credited.getBalance(), amount, now);
    }

    private Account find(Long id) {
        return accounts.findById(id).orElseThrow(AccountNotFoundException::new);
    }
}
