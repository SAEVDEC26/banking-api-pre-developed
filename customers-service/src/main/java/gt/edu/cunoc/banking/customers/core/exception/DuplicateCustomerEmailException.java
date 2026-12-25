package gt.edu.cunoc.banking.customers.core.exception;

import gt.edu.cunoc.banking.shared.errors.ConflictException;

public class DuplicateCustomerEmailException extends ConflictException {

    public DuplicateCustomerEmailException(String email) {
        super("El correo ya esta registrado: " + email);
    }
}
