package gt.edu.cunoc.banking.accounts.core.readmodel;

import gt.edu.cunoc.banking.accounts.domain.AccountStatus;
import gt.edu.cunoc.banking.accounts.domain.AccountType;
import gt.edu.cunoc.banking.accounts.domain.Currency;
import java.math.BigDecimal;

// Modelo de lectura de una cuenta.
public record AccountDetails(Long id, Long customerId, AccountType type, BigDecimal balance, BigDecimal available,
        Currency currency, AccountStatus status) {
}
