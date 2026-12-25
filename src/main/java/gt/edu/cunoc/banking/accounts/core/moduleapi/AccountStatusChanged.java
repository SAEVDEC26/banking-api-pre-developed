package gt.edu.cunoc.banking.accounts.core.moduleapi;

import java.time.Instant;

// Evento público de accounts: la cuenta se bloqueó, se reactivó o se cerró (ACTIVE, BLOCKED o CLOSED).
public record AccountStatusChanged(Long accountId, Long customerId, String status, Instant occurredAt) {
}
