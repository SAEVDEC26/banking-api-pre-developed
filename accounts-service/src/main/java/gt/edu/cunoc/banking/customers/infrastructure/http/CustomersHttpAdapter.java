package gt.edu.cunoc.banking.customers.infrastructure.http;

import gt.edu.cunoc.banking.customers.core.moduleapi.CustomersUnavailableException;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerLookup;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

// Implementa el contrato de siempre llamando a customers-service. Traduce las respuestas HTTP a lo que entiende
// el negocio: 404 es "no existe" y cualquier otro fallo es "no disponible" (503).
@Component
class CustomersHttpAdapter implements ICustomerLookup {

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
    public boolean existsById(Long id) {
        try {
            client.findById(id);
            return true;
        } catch (HttpClientErrorException.NotFound notFound) {
            return false;
        } catch (RestClientException | IllegalStateException failure) {   // IllegalState: sin instancias en Eureka
            throw unavailable(failure);
        }
    }

    // Circuito abierto: no se llama al servicio y se responde de inmediato. Repite la firma del método protegido.
    private boolean circuitOpen(Long id, CallNotPermittedException open) {
        throw new CustomersUnavailableException();
    }

    private static CustomersUnavailableException unavailable(RuntimeException failure) {
        log.warn("customers-service no respondió: {}", failure.getMessage());
        return new CustomersUnavailableException();
    }
}
