package gt.edu.cunoc.banking.accounts.usecases.transfer.core;

import gt.edu.cunoc.banking.shared.errors.ExternalServiceUnavailableException;

public class ExchangeRateUnavailableException extends ExternalServiceUnavailableException {

    public ExchangeRateUnavailableException() {
        super("No se pudo obtener el tipo de cambio; la transferencia no se realizó. Intente más tarde");
    }
}
