package gt.edu.cunoc.banking.customers.core.moduleapi;

import gt.edu.cunoc.banking.shared.errors.ExternalServiceUnavailableException;

public class CustomersUnavailableException extends ExternalServiceUnavailableException {

    public CustomersUnavailableException() {
        super("El servicio de clientes no está disponible; la operación no se realizó. Intente más tarde");
    }
}
