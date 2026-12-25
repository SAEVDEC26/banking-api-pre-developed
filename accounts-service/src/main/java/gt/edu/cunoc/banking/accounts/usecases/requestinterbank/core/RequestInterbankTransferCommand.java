package gt.edu.cunoc.banking.accounts.usecases.requestinterbank.core;

import java.math.BigDecimal;

public record RequestInterbankTransferCommand(Long sourceAccountId, String bankCode, String targetAccount,
        BigDecimal amount, String idempotencyKey) {
}
