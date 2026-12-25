package gt.edu.cunoc.banking;

import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerEmailTakenException;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerSummary;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerLookup;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerRegistration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

// Doble de customers-service para las pruebas: mismo contrato, en memoria y sin HTTP. Está en el paquete raíz de la
// aplicación, así que Spring lo encuentra al cargar el contexto de prueba y lo prefiere al adaptador real.
@Primary
@Component
public class FakeCustomers implements ICustomerLookup, ICustomerRegistration {

    private final Map<Long, CustomerSummary> byId = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    @Override
    public boolean existsById(Long id) {
        return byId.containsKey(id);
    }

    @Override
    public Optional<CustomerSummary> findSummaryById(Long id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public CustomerSummary register(String name, String email) {
        if (byId.values().stream().anyMatch(customer -> customer.email().equals(email))) {
            throw new CustomerEmailTakenException();
        }
        CustomerSummary created = new CustomerSummary(ids.incrementAndGet(), name, email);
        byId.put(created.id(), created);
        return created;
    }
}
