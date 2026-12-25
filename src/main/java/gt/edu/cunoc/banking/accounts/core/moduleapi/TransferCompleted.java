package gt.edu.cunoc.banking.accounts.core.moduleapi;

import java.math.BigDecimal;
import gt.edu.cunoc.banking.shared.events.DomainEvent;
import java.time.Instant;

// Evento público de accounts: una transferencia se confirmó. holderId es el titular de la cuenta de origen.
// amount está en la moneda de la cuenta de origen; currency viaja como texto (código ISO 4217).
public record TransferCompleted(Long sourceAccountId, Long targetAccountId, Long holderId,
        BigDecimal amount, String currency, Instant occurredAt)
        implements DomainEvent {
}
