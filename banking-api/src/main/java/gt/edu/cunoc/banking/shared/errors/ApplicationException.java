package gt.edu.cunoc.banking.shared.errors;

// Error de aplicación: describe el problema sin conocer HTTP.
public abstract class ApplicationException extends RuntimeException {

    protected ApplicationException(String message) {
        super(message);
    }
}
