package gt.edu.cunoc.banking.accounts.usecases.transfer.core;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransferResult(UUID transferId, Long sourceAccountId, BigDecimal sourceBalance,
        Long targetAccountId, BigDecimal targetBalance, BigDecimal amount, Instant occurredAt) {
}
