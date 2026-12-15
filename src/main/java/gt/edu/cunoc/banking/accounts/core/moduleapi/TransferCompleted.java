package gt.edu.cunoc.banking.accounts.core.moduleapi;

import java.math.BigDecimal;
import java.time.Instant;

// Evento público de accounts: una transferencia se confirmó. holderId es el titular de la cuenta de origen.
public record TransferCompleted(Long sourceAccountId, Long targetAccountId, Long holderId,
        BigDecimal amount, Instant occurredAt) {
}
