package gt.edu.cunoc.banking.accounts.core.readmodel;

import gt.edu.cunoc.banking.accounts.domain.AccountType;
import java.math.BigDecimal;

// Modelo de lectura de una cuenta.
public record AccountDetails(Long id, Long customerId, AccountType type, BigDecimal balance) {
}
