package gt.edu.cunoc.banking.identity.usecases.register.core;

import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerSummary;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerRegistration;
import gt.edu.cunoc.banking.identity.core.exception.UsernameTakenException;
import gt.edu.cunoc.banking.identity.core.moduleapi.UserRegistered;
import gt.edu.cunoc.banking.identity.core.port.out.IPasswordHasher;
import gt.edu.cunoc.banking.identity.core.port.out.IUserRepository;
import gt.edu.cunoc.banking.identity.domain.AppUser;
import gt.edu.cunoc.banking.identity.domain.Role;
import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

// Caso de uso "autorregistro": crea el cliente (en customers-service, por HTTP) y después su usuario (aquí).
// Ya no hay una transacción que cubra las dos escrituras: si la segunda falla, queda un cliente sin usuario.
// Es un estado incompleto, pero no incorrecto: un cajero puede atender a ese cliente. Cuando el estado intermedio
// sí hace daño (dinero), hace falta una SAGA.
// Siempre crea un cliente nuevo. Vincular el usuario a un cliente que ya existe solo por su correo permitiría
// que cualquiera se apropiara de sus cuentas.
@Service
public class RegisterUserUseCase {

    private final IUserRepository users;
    private final IPasswordHasher passwords;
    private final ICustomerRegistration customers;
    private final ApplicationEventPublisher events;
    private final TransactionOperations transactions;

    public RegisterUserUseCase(IUserRepository users, IPasswordHasher passwords, ICustomerRegistration customers,
            ApplicationEventPublisher events, TransactionOperations transactions) {
        this.users = users;
        this.passwords = passwords;
        this.customers = customers;
        this.events = events;
        this.transactions = transactions;
    }

    public RegisterUserResult execute(RegisterUserCommand command) {
        if (users.findByUsername(command.username()).isPresent()) {
            throw new UsernameTakenException();
        }
        CustomerSummary customer = customers.register(command.name(), command.email());
        return transactions.execute(status -> saveUser(command, customer));
    }

    private RegisterUserResult saveUser(RegisterUserCommand command, CustomerSummary customer) {
        AppUser user = users.save(new AppUser(null, command.username(), passwords.hash(command.password()),
            Role.CUSTOMER, customer.id()));   // el autorregistro nunca crea cajeros
        events.publishEvent(new UserRegistered(user.username(), user.customerId(), Instant.now()));
        return new RegisterUserResult(user.username(), user.customerId());
    }
}
