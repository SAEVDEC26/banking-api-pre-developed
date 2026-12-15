package gt.edu.cunoc.banking.notifications.infrastructure.notification;

import gt.edu.cunoc.banking.notifications.core.port.out.IEmailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Adaptador secundario: simula el proveedor de correo imprimiendo en consola.
// Con banking.email.simulate-failure=true falla siempre (demostración del registro FALLIDA).
@Component
class ConsoleEmailSender implements IEmailSender {
    private final boolean simulateFailure;

    ConsoleEmailSender(@Value("${banking.email.simulate-failure:false}") boolean simulateFailure) {
        this.simulateFailure = simulateFailure;
    }

    @Override
    public void send(String to, String subject, String body) {
        if (simulateFailure) {
            throw new IllegalStateException("Proveedor de correo no disponible (simulado)");
        }
        System.out.printf("[EMAIL SIMULADO] %s a %s: %s%n", subject, to, body);
    }
}
