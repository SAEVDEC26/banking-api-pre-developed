package gt.edu.cunoc.banking.customers.infrastructure.http;

import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerEmailTakenException;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerSummary;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomersUnavailableException;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerLookup;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerRegistration;
import java.util.Optional;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

// Implementa el contrato de siempre llamando a customers-service. Traduce las respuestas HTTP a lo que entiende
// el negocio: 404 es "no existe", 409 es "correo repetido" y cualquier otro fallo es "no disponible" (503).
@Component
class CustomersHttpAdapter implements ICustomerLookup, ICustomerRegistration {

    private static final Logger log = LoggerFactory.getLogger(CustomersHttpAdapter.class);

    private static final String SERVICE = "customers-service";

    private final ICustomersClient client;

    CustomersHttpAdapter(ICustomersClient client) {
        this.client = client;
    }

    // Retry por fuera y CircuitBreaker por dentro: cada intento cuenta para el circuito.
    @Override
    @Retry(name = SERVICE, fallbackMethod = "circuitOpen")
    @CircuitBreaker(name = SERVICE)
    public Optional<CustomerSummary> findSummaryById(Long id) {
        try {
            return Optional.of(client.findById(id));
        } catch (HttpClientErrorException.NotFound notFound) {
            return Optional.empty();
        } catch (RestClientException | IllegalStateException failure) {   // IllegalState: sin instancias en Eureka
            throw unavailable(failure);
        }
    }

    // Sin @Retry: si la respuesta se perdió, el cliente pudo quedar creado y repetir daría un 409 engañoso.
    @Override
    @CircuitBreaker(name = SERVICE, fallbackMethod = "circuitOpen")
    public CustomerSummary register(String name, String email) {
        try {
            return client.register(new ICustomersClient.RegisterCustomerRequest(name, email));
        } catch (HttpClientErrorException.Conflict conflict) {
            throw new CustomerEmailTakenException();
        } catch (RestClientException | IllegalStateException failure) {
            throw unavailable(failure);
        }
    }

    // Circuito abierto: no se llama al servicio y se responde de inmediato. Repite la firma del método protegido.
    private Optional<CustomerSummary> circuitOpen(Long id, CallNotPermittedException open) {
        throw new CustomersUnavailableException();
    }

    private CustomerSummary circuitOpen(String name, String email, CallNotPermittedException open) {
        throw new CustomersUnavailableException();
    }

    private static CustomersUnavailableException unavailable(RuntimeException failure) {
        log.warn("customers-service no respondió: {}", failure.getMessage());
        return new CustomersUnavailableException();
    }
}
