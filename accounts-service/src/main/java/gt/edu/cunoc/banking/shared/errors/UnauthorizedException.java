package gt.edu.cunoc.banking.shared.errors;

// No se pudo comprobar quién hace la petición (credenciales o token inválidos).
public abstract class UnauthorizedException extends ApplicationException {

    protected UnauthorizedException(String message) {
        super(message);
    }
}
