package gt.edu.cunoc.banking.customers.core.moduleapi;

import gt.edu.cunoc.banking.shared.errors.ConflictException;

public class CustomerEmailTakenException extends ConflictException {

    public CustomerEmailTakenException() {
        super("Ya existe un cliente con ese correo");
    }
}
