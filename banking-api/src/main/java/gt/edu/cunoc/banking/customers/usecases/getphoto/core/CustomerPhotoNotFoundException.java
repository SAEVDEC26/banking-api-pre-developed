package gt.edu.cunoc.banking.customers.usecases.getphoto.core;

import gt.edu.cunoc.banking.shared.errors.NotFoundException;

public class CustomerPhotoNotFoundException extends NotFoundException {

    public CustomerPhotoNotFoundException() {
        super("El cliente no tiene fotografía");
    }
}
