package gt.edu.cunoc.banking.customers.infrastructure.internalapi;

import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerNotFoundException;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerSummary;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerLookup;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerRegistration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// Lo que antes era una llamada a ICustomerLookup dentro del mismo proceso, ahora por HTTP y solo para otros
// servicios. El Gateway no publica /internal/**.
@RestController
class InternalCustomersEndpoint {

    private final ICustomerLookup customers;
    private final ICustomerRegistration registration;

    InternalCustomersEndpoint(ICustomerLookup customers, ICustomerRegistration registration) {
        this.customers = customers;
        this.registration = registration;
    }

    @GetMapping("/internal/v1/customers/{id}")
    CustomerSummary find(@PathVariable Long id) {
        return customers.findSummaryById(id)
            .orElseThrow(() -> new CustomerNotFoundException("Cliente no encontrado"));
    }

    @PostMapping("/internal/v1/customers")
    ResponseEntity<CustomerSummary> register(@RequestBody RegisterCustomerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(registration.register(request.name(), request.email()));
    }

    record RegisterCustomerRequest(String name, String email) {
    }
}
