package gt.edu.cunoc.banking.accounts.usecases.open.core;

import gt.edu.cunoc.banking.accounts.domain.AccountType;

public record OpenAccountCommand(Long customerId, AccountType type) {
}
