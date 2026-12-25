package gt.edu.cunoc.banking.accounts.domain;

import gt.edu.cunoc.banking.shared.errors.BusinessRuleException;

// La lanza la raíz del agregado: la regla de fondos es parte del dominio de cuentas.
public class InsufficientFundsException extends BusinessRuleException {

    public InsufficientFundsException() {
        super("Fondos insuficientes en la cuenta de origen");
    }
}
