package gt.edu.cunoc.banking.shared.errors;

// La entrada no cumple una regla que el Request no puede declarar.
public abstract class InvalidInputException extends ApplicationException {

    protected InvalidInputException(String message) {
        super(message);
    }
}
