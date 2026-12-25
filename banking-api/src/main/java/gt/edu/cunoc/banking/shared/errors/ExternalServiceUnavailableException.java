package gt.edu.cunoc.banking.shared.errors;

// Un servicio externo del que depende la operación no respondió a tiempo o respondió con error.
// La operación no se realizó; se puede reintentar más tarde.
public abstract class ExternalServiceUnavailableException extends ApplicationException {

    protected ExternalServiceUnavailableException(String message) {
        super(message);
    }
}
