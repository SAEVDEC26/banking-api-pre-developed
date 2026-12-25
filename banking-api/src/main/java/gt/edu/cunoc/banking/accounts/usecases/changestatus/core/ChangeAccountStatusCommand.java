package gt.edu.cunoc.banking.accounts.usecases.changestatus.core;

import gt.edu.cunoc.banking.accounts.domain.AccountStatus;

public record ChangeAccountStatusCommand(Long accountId, AccountStatus status) {
}
