package gt.edu.cunoc.banking.notifications.core.event;

import gt.edu.cunoc.banking.notifications.core.port.out.IContactRepository;
import gt.edu.cunoc.banking.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.banking.notifications.domain.Contact;
import gt.edu.cunoc.banking.notifications.domain.Notification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Qué hace este servicio con cada evento. Solo deja el aviso PENDIENTE en la base; el correo lo envía después
// NotificationDispatchJob. Así, un servidor de correo lento no retiene los mensajes de la cola.
@Component
public class NotificationEvents {

    private final INotificationRepository notifications;
    private final IContactRepository contacts;

    NotificationEvents(INotificationRepository notifications, IContactRepository contacts) {
        this.notifications = notifications;
        this.contacts = contacts;
    }

    @Transactional
    public void customerRegistered(CustomerSnapshot customer) {
        saveContact(customer);
        notify(customer.email(), "BIENVENIDA", "Bienvenida", "Su registro en el banco se completó.");
    }

    @Transactional
    public void customerUpdated(CustomerSnapshot customer) {
        saveContact(customer);
    }

    // El evento no trae el correo: se busca en la copia local, sin llamar a customers.
    @Transactional
    public void transferCompleted(TransferCompleted transfer) {
        Contact holder = contacts.findByCustomerId(transfer.holderId())
            .orElseThrow(() -> new ContactNotFoundException(transfer.holderId()));
        notify(holder.email(), "TRANSFERENCIA", "Transferencia realizada",
            "Transferencia de " + transfer.amount() + " " + transfer.currency() + " desde la cuenta "
                + transfer.sourceAccountId() + " hacia la cuenta " + transfer.targetAccountId() + ".");
    }

    private void saveContact(CustomerSnapshot customer) {
        contacts.save(new Contact(customer.customerId(), customer.name(), customer.email(), customer.occurredAt()));
    }

    private void notify(String to, String kind, String subject, String body) {
        notifications.save(Notification.pending(to, kind, subject, body));
    }
}
