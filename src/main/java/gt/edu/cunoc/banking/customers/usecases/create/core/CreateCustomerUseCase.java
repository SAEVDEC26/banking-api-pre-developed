package gt.edu.cunoc.banking.customers.usecases.create.core;

import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerRegistered;
import gt.edu.cunoc.banking.customers.core.exception.DuplicateCustomerEmailException;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerSummary;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerRegistration;
import gt.edu.cunoc.banking.customers.core.port.out.ICustomerRepository;
import gt.edu.cunoc.banking.customers.core.CustomerInputNormalizer;
import gt.edu.cunoc.banking.customers.domain.Customer;
import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "registrar cliente": recibe un Command y devuelve un Result, sin conocer HTTP.
@Service
public class CreateCustomerUseCase implements ICustomerRegistration {
    private final ICustomerRepository customers;
    private final ApplicationEventPublisher events;

    public CreateCustomerUseCase(ICustomerRepository customers, ApplicationEventPublisher events) {
        this.customers = customers;
        this.events = events;
    }

    @Transactional
    public CreateCustomerResult execute(CreateCustomerCommand command) {
        String name = CustomerInputNormalizer.normalizeName(command.name());
        String email = CustomerInputNormalizer.normalizeEmail(command.email());
        if (customers.existsByEmail(email)) {
            throw new DuplicateCustomerEmailException(email);
        }

        Customer saved = customers.save(new Customer(name, email));
        // El publicador no conoce a los suscriptores: solo anuncia que el cliente se registró.
        events.publishEvent(new CustomerRegistered(saved.getId(), saved.getName(), saved.getEmail(),
            Instant.now()));
        return new CreateCustomerResult(saved.getId(), saved.getName(),
            saved.getEmail(), saved.getPhotoReference());
    }

    // La misma alta, ofrecida a otros módulos con el contrato publicado en moduleapi.
    @Override
    @Transactional
    public CustomerSummary register(String name, String email) {
        CreateCustomerResult created = execute(new CreateCustomerCommand(name, email));
        return new CustomerSummary(created.id(), created.name(), created.email());
    }
}
