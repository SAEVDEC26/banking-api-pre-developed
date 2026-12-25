package gt.edu.cunoc.banking.notifications.core.event;

// Llegó un aviso para un cliente del que todavía no se recibió el contacto.
public class ContactNotFoundException extends RuntimeException {

    ContactNotFoundException(Long customerId) {
        super("Todavía no hay contacto del cliente " + customerId);
    }
}
