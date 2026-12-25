package gt.edu.cunoc.banking.accounts.domain;

import gt.edu.cunoc.banking.shared.errors.BusinessRuleException;

public class AccountNotEmptyException extends BusinessRuleException {

    public AccountNotEmptyException() {
        super("Solo se puede cerrar una cuenta con saldo cero");
    }
}
