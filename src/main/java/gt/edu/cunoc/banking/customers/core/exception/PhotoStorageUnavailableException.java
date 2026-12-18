package gt.edu.cunoc.banking.customers.core.exception;

import gt.edu.cunoc.banking.shared.errors.ExternalServiceUnavailableException;

// El almacenamiento de objetos no respondió o rechazó la operación: 503, se puede reintentar.
public class PhotoStorageUnavailableException extends ExternalServiceUnavailableException {

    public PhotoStorageUnavailableException() {
        super("El almacenamiento de fotografías no está disponible. Intente más tarde");
    }
}
