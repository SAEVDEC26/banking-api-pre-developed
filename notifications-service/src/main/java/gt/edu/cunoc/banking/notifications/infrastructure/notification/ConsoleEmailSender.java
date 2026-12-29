package gt.edu.cunoc.banking.notifications.infrastructure.notification;

import gt.edu.cunoc.banking.notifications.core.port.out.IEmailSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

// Adaptador secundario: simula el proveedor de correo escribiendo en el log (banking.email.sender=console).
// Con banking.email.simulate-failure=true falla siempre (demostración del registro FALLIDA).
@Component
@ConditionalOnProperty(name = "banking.email.sender", havingValue = "console")
class ConsoleEmailSender implements IEmailSender {

    private static final Logger log = LoggerFactory.getLogger(ConsoleEmailSender.class);
    private final boolean simulateFailure;

    ConsoleEmailSender(@Value("${banking.email.simulate-failure:false}") boolean simulateFailure) {
        this.simulateFailure = simulateFailure;
    }

    @Override
    public void send(String to, String subject, String body) {
        if (simulateFailure) {
            throw new IllegalStateException("Proveedor de correo no disponible (simulado)");
        }
        // Ni el cuerpo ni el correo completo van al log: son datos personales.
        log.info("[EMAIL SIMULADO] {} a {}", subject, RecipientMask.mask(to));
    }

}
