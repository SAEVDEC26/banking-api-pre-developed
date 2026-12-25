package gt.edu.cunoc.banking.customers.core.exception;

import gt.edu.cunoc.banking.shared.errors.InvalidInputException;

public class InvalidCustomerPhotoException extends InvalidInputException {

    public InvalidCustomerPhotoException(String message) {
        super(message);
    }
}
