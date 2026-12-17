package gt.edu.cunoc.banking.identity.core.exception;

import gt.edu.cunoc.banking.shared.errors.UnauthorizedException;

// Mismo mensaje si el usuario no existe o la contraseña no coincide: no revela qué falló.
public class InvalidCredentialsException extends UnauthorizedException {

    public InvalidCredentialsException() {
        super("Usuario o contraseña incorrectos");
    }
}
