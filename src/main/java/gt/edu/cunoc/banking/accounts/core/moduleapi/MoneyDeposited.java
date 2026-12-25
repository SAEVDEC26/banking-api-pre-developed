package gt.edu.cunoc.banking.accounts.core.moduleapi;

import java.math.BigDecimal;
import java.time.Instant;

// Evento público de accounts: se acreditó un depósito en ventanilla. holderId es el titular de la cuenta.
public record MoneyDeposited(Long movementId, Long accountId, Long holderId, BigDecimal amount,
        String currency, Instant occurredAt) {
}
