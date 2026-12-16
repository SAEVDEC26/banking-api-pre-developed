package gt.edu.cunoc.banking.customers.core.event;

import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerRegistered;
import gt.edu.cunoc.banking.customers.core.port.out.IEmailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

// Suscriptor: envía la bienvenida solo si la transacción del registro se confirmó.
@Component
class WelcomeEmailListener {
    private final IEmailSender emailSender;

    WelcomeEmailListener(IEmailSender emailSender) {
        this.emailSender = emailSender;
    }

    @TransactionalEventListener // por defecto: AFTER_COMMIT
    void on(CustomerRegistered event) {
        emailSender.sendWelcome(event.email());
    }
}
