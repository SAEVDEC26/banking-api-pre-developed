package gt.edu.cunoc.banking.notifications.core.event;

import gt.edu.cunoc.banking.accounts.core.moduleapi.TransferCompleted;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerRegistered;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerLookup;
import gt.edu.cunoc.banking.notifications.core.NotificationSender;
import gt.edu.cunoc.banking.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.banking.notifications.domain.Notification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

// Suscriptores: actúan después del commit de la operación original, en su propia transacción.
// Un fallo del envío no revierte nada: el aviso queda PENDIENTE y NotificationRetryJob lo reintenta.
@Component
class NotificationListeners {
    private final INotificationRepository notifications;
    private final NotificationSender sender;
    private final ICustomerLookup customers;

    NotificationListeners(INotificationRepository notifications, NotificationSender sender,
            ICustomerLookup customers) {
        this.notifications = notifications;
        this.sender = sender;
        this.customers = customers;
    }

    @TransactionalEventListener                        // AFTER_COMMIT por defecto
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void on(CustomerRegistered event) {
        notify(event.email(), "BIENVENIDA", "Bienvenida", "Su registro en el banco se completó.");
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void on(TransferCompleted event) {
        String to = customers.findSummaryById(event.holderId()).orElseThrow().email();
        notify(to, "TRANSFERENCIA", "Transferencia realizada",
            "Transferencia de " + event.amount() + " " + event.currency() + " desde la cuenta " + event.sourceAccountId()
                + " hacia la cuenta " + event.targetAccountId() + ".");
    }

    private void notify(String to, String kind, String subject, String body) {
        sender.attempt(notifications.save(Notification.pending(to, kind, subject, body)));
    }
}
