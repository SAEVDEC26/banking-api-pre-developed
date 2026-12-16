package gt.edu.cunoc.banking.accounts.core.exception;

import gt.edu.cunoc.banking.shared.errors.InvalidInputException;

public class InvalidDateRangeException extends InvalidInputException {

    public InvalidDateRangeException() {
        super("La fecha inicial no puede ser posterior a la fecha final");
    }
}
