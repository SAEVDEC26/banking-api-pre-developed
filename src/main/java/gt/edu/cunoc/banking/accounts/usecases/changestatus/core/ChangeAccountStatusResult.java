package gt.edu.cunoc.banking.accounts.usecases.changestatus.core;

import gt.edu.cunoc.banking.accounts.domain.AccountStatus;

public record ChangeAccountStatusResult(Long id, AccountStatus status) {
}
