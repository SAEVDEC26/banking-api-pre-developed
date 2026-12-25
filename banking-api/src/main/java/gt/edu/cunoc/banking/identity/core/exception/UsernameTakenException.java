package gt.edu.cunoc.banking.identity.core.exception;

import gt.edu.cunoc.banking.shared.errors.ConflictException;

public class UsernameTakenException extends ConflictException {

    public UsernameTakenException() {
        super("El nombre de usuario ya está en uso");
    }
}
