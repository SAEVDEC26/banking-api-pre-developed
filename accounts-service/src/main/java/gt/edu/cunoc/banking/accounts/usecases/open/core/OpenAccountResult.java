package gt.edu.cunoc.banking.accounts.usecases.open.core;

import gt.edu.cunoc.banking.accounts.domain.AccountStatus;
import gt.edu.cunoc.banking.accounts.domain.AccountType;
import gt.edu.cunoc.banking.accounts.domain.Currency;
import java.math.BigDecimal;

public record OpenAccountResult(Long id, Long customerId, AccountType type, BigDecimal balance,
        Currency currency, AccountStatus status) {
}
