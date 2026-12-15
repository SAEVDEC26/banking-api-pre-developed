package gt.edu.cunoc.banking.notifications.core.port.out;

// Puerto: contrato definido por quien lo necesita, no por el proveedor de correo.
public interface IEmailSender {

    void send(String to, String subject, String body);
}
