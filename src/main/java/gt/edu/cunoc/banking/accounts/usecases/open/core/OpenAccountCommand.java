package gt.edu.cunoc.banking.accounts.usecases.open.core;

import gt.edu.cunoc.banking.accounts.domain.AccountType;
import gt.edu.cunoc.banking.accounts.domain.Currency;

// Si no se indica la moneda, la cuenta se abre en quetzales.
public record OpenAccountCommand(Long customerId, AccountType type, Currency currency) {
}
