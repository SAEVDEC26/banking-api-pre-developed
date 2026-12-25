package gt.edu.cunoc.banking.customers.usecases.edit.core;

import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerNotFoundException;
import gt.edu.cunoc.banking.customers.core.exception.DuplicateCustomerEmailException;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerUpdated;
import gt.edu.cunoc.banking.customers.core.port.out.ICustomerRepository;
import gt.edu.cunoc.banking.customers.core.CustomerInputNormalizer;
import gt.edu.cunoc.banking.customers.domain.Customer;
import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "editar cliente": cambia nombre y correo con la misma normalización que el registro.
@Service
public class EditCustomerUseCase {

    private final ICustomerRepository customers;
    private final ApplicationEventPublisher events;

    public EditCustomerUseCase(ICustomerRepository customers, ApplicationEventPublisher events) {
        this.customers = customers;
        this.events = events;
    }

    @Transactional
    public EditCustomerResult execute(EditCustomerCommand command) {
        String name = CustomerInputNormalizer.normalizeName(command.name());
        String email = CustomerInputNormalizer.normalizeEmail(command.email());

        Customer customer = customers.findById(command.id())
            .orElseThrow(() -> new CustomerNotFoundException("Cliente no encontrado"));

        // Conservar el propio correo no es un duplicado: solo se valida si cambia.
        if (!email.equals(customer.getEmail()) && customers.existsByEmail(email)) {
            throw new DuplicateCustomerEmailException(email);
        }

        customer.setName(name);
        customer.setEmail(email);

        Customer saved = customers.save(customer);
        events.publishEvent(new CustomerUpdated(saved.getId(), saved.getName(), saved.getEmail(),
            Instant.now()));
        return new EditCustomerResult(saved.getId(), saved.getName(), saved.getEmail());
    }
}
