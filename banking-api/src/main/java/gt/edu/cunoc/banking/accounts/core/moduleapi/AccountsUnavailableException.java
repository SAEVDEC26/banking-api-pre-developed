package gt.edu.cunoc.banking.accounts.core.moduleapi;

import gt.edu.cunoc.banking.shared.errors.ExternalServiceUnavailableException;

public class AccountsUnavailableException extends ExternalServiceUnavailableException {

    public AccountsUnavailableException() {
        super("El servicio de cuentas no está disponible. Intente más tarde");
    }
}
