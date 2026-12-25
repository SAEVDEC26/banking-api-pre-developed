package gt.edu.cunoc.banking.accounts.usecases.deposit.core;

import gt.edu.cunoc.banking.accounts.domain.Currency;
import java.math.BigDecimal;
import java.time.Instant;

// replayed: la operación ya se había hecho con esta misma clave; no se aplicó otra vez.
public record DepositResult(Long movementId, Long accountId, BigDecimal amount, BigDecimal balance,
        Currency currency, Instant occurredAt, boolean replayed) {
}
