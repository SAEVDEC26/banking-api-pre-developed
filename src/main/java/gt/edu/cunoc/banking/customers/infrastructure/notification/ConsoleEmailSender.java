package gt.edu.cunoc.banking.customers.infrastructure.notification;

import gt.edu.cunoc.banking.customers.core.port.out.IEmailSender;
import org.springframework.stereotype.Component;

// Adaptador secundario: simula el proveedor de correo imprimiendo en consola.
@Component
class ConsoleEmailSender implements IEmailSender {

    @Override
    public void sendWelcome(String email) {
        System.out.printf("[EMAIL SIMULADO] Bienvenida a %s%n", email);
    }
}
