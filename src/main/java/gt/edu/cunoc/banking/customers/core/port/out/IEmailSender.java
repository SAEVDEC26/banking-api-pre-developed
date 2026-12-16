package gt.edu.cunoc.banking.customers.core.port.out;

// Puerto: contrato definido por quien lo necesita, no por el proveedor de correo.
public interface IEmailSender {

    void sendWelcome(String email);
}
