package gt.edu.cunoc.banking.accounts.core.exception;

import gt.edu.cunoc.banking.shared.errors.NotFoundException;

public class InterbankTransferNotFoundException extends NotFoundException {

    public InterbankTransferNotFoundException() {
        super("Transferencia no encontrada");
    }
}
