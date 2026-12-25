package gt.edu.cunoc.banking.accounts.core.moduleapi;

import java.time.Instant;

// Evento público de accounts: se abrió una cuenta. customerId es el titular; tipo y moneda viajan como texto.
public record AccountOpened(Long accountId, Long customerId, String type, String currency, Instant occurredAt) {
}
