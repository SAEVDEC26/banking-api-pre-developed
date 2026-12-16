package gt.edu.cunoc.banking.accounts.usecases.open.core;

import gt.edu.cunoc.banking.accounts.domain.AccountType;
import java.math.BigDecimal;

public record OpenAccountResult(Long id, Long customerId, AccountType type, BigDecimal balance) {
}
