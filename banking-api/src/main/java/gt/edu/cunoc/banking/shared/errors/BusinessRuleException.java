package gt.edu.cunoc.banking.shared.errors;

// La petición es válida, pero viola una regla de negocio que depende de los datos guardados.
public abstract class BusinessRuleException extends ApplicationException {

    protected BusinessRuleException(String message) {
        super(message);
    }
}
