package gt.edu.cunoc.banking.customers.infrastructure.http;

import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerSummary;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

// Cliente HTTP declarado como interfaz: Spring genera la implementación. No tiene host ni puerto; el nombre del
// grupo (customers-service) se resuelve en Eureka y LoadBalancer elige la instancia.
@HttpExchange("/internal/v1/customers")
interface ICustomersClient {

    @GetExchange("/{id}")
    CustomerSummary findById(@PathVariable Long id);

    @PostExchange
    CustomerSummary register(@RequestBody RegisterCustomerRequest request);

    record RegisterCustomerRequest(String name, String email) {
    }
}
