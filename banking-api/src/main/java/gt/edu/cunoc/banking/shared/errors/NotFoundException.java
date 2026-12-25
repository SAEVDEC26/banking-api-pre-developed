package gt.edu.cunoc.banking.shared.errors;

// El recurso solicitado no existe.
public abstract class NotFoundException extends ApplicationException {

    protected NotFoundException(String message) {
        super(message);
    }
}
