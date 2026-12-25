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
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "autorregistro": crea el cliente y su usuario. En el monolito las dos escrituras van en la misma
// transacción: si el usuario no se puede guardar, tampoco queda el cliente.
// Siempre crea un cliente nuevo. Vincular el usuario a un cliente que ya existe solo por su correo permitiría
// que cualquiera se apropiara de sus cuentas.
@Service
public class RegisterUserUseCase {

    private final IUserRepository users;
    private final IPasswordHasher passwords;
    private final ICustomerRegistration customers;
    private final ApplicationEventPublisher events;

    public RegisterUserUseCase(IUserRepository users, IPasswordHasher passwords, ICustomerRegistration customers,
            ApplicationEventPublisher events) {
        this.users = users;
        this.passwords = passwords;
        this.customers = customers;
        this.events = events;
    }

    @Transactional
    public RegisterUserResult execute(RegisterUserCommand command) {
        if (users.findByUsername(command.username()).isPresent()) {
            throw new UsernameTakenException();
        }
        CustomerSummary customer = customers.register(command.name(), command.email());
        AppUser user = users.save(new AppUser(null, command.username(), passwords.hash(command.password()),
            Role.CUSTOMER, customer.id()));   // el autorregistro nunca crea cajeros
        events.publishEvent(new UserRegistered(user.username(), user.customerId(), Instant.now()));
        return new RegisterUserResult(user.username(), user.customerId());
    }
}
