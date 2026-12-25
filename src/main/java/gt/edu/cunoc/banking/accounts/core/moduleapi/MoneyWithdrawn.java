package gt.edu.cunoc.banking.accounts.core.moduleapi;

import java.math.BigDecimal;
import gt.edu.cunoc.banking.shared.events.DomainEvent;
import java.time.Instant;

// Evento público de accounts: se entregó un retiro en ventanilla. holderId es el titular de la cuenta.
public record MoneyWithdrawn(Long movementId, Long accountId, Long holderId, BigDecimal amount,
        String currency, Instant occurredAt)
        implements DomainEvent {
}
