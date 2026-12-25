package gt.edu.cunoc.banking.notifications.core.port.out;

import gt.edu.cunoc.banking.notifications.domain.Contact;
import java.util.Optional;

public interface IContactRepository {

    // Guarda el contacto solo si es más reciente que el que ya hay: los eventos pueden llegar en desorden.
    void save(Contact contact);

    Optional<Contact> findByCustomerId(Long customerId);
}
