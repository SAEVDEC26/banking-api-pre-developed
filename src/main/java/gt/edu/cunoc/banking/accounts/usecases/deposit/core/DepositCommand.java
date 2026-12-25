package gt.edu.cunoc.banking.accounts.usecases.deposit.core;

import java.math.BigDecimal;

// amount va en la moneda de la cuenta. idempotencyKey la genera el cliente, una por operación.
public record DepositCommand(Long accountId, BigDecimal amount, String idempotencyKey) {
}
