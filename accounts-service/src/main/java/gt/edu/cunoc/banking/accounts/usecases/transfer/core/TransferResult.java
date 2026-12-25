package gt.edu.cunoc.banking.accounts.usecases.transfer.core;

import gt.edu.cunoc.banking.accounts.domain.Currency;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// amount se debita en la moneda de origen; creditedAmount se acredita en la de destino.
// exchangeRate es null cuando las dos cuentas tienen la misma moneda.
public record TransferResult(UUID transferId, Long sourceAccountId, BigDecimal sourceBalance,
        Long targetAccountId, BigDecimal targetBalance, BigDecimal amount, Currency currency,
        BigDecimal creditedAmount, Currency creditedCurrency, BigDecimal exchangeRate, Instant occurredAt) {
}
