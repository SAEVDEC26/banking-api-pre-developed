package gt.edu.cunoc.banking.accounts.core.exception;

import gt.edu.cunoc.banking.shared.errors.ConflictException;

// La clave ya identifica otra operación: no se puede saber cuál de las dos quiso repetir el cliente.
public class IdempotencyKeyReusedException extends ConflictException {

    public IdempotencyKeyReusedException() {
        super("La clave de idempotencia ya se usó en otra operación");
    }
}
