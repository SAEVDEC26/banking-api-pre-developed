package gt.edu.cunoc.banking.accounts.core.exception;

import gt.edu.cunoc.banking.shared.errors.BusinessRuleException;

public class InsufficientFundsException extends BusinessRuleException {

    public InsufficientFundsException() {
        super("Fondos insuficientes en la cuenta de origen");
    }
}
