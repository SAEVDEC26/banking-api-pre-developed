package gt.edu.cunoc.banking.accounts.domain;

import gt.edu.cunoc.banking.shared.errors.BusinessRuleException;

public class AccountNotActiveException extends BusinessRuleException {

    public AccountNotActiveException(AccountStatus status) {
        super(status == AccountStatus.CLOSED ? "La cuenta está cerrada" : "La cuenta está bloqueada");
    }
}
