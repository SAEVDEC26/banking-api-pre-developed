package gt.edu.cunoc.banking.notifications.infrastructure.notification;

import gt.edu.cunoc.banking.notifications.core.port.out.IEmailSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Adaptador secundario: simula el proveedor de correo escribiendo en el log.
// Con banking.email.simulate-failure=true falla siempre (demostración del registro FALLIDA).
@Component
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
        log.info("[EMAIL SIMULADO] {} a {}", subject, mask(to));
    }

    // ana.lopez@example.com -> a***@example.com
    static String mask(String email) {
        int at = email.indexOf('@');
        return at <= 0 ? "***" : email.charAt(0) + "***" + email.substring(at);
    }
}
