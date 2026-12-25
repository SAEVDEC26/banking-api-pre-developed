package gt.edu.cunoc.banking.accounts.usecases.transfer.core;

import java.math.BigDecimal;

public record TransferCommand(Long sourceAccountId, Long targetAccountId, BigDecimal amount) {
}
