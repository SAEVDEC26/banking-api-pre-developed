package gt.edu.cunoc.banking.shared.errors;

// La operación choca con el estado actual de los datos.
public abstract class ConflictException extends ApplicationException {

    protected ConflictException(String message) {
        super(message);
    }
}
