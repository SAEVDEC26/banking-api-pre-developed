package gt.edu.cunoc.banking.customers.usecases.get.core;

import gt.edu.cunoc.banking.customers.core.readmodel.CustomerDetails;
import gt.edu.cunoc.banking.customers.core.exception.CustomerNotFoundException;
import gt.edu.cunoc.banking.customers.core.port.out.ICustomerQueryRepository;

// Variante estricta: sin anotaciones de Spring; se registra con @Bean en BankingConfiguration.
public class GetCustomerUseCase {
    private final ICustomerQueryRepository customers;

    public GetCustomerUseCase(ICustomerQueryRepository customers) {
        this.customers = customers;
    }

    public CustomerDetails execute(GetCustomerQuery query) {
        return customers.findDetailsById(query.id())
            .orElseThrow(() -> new CustomerNotFoundException("Cliente no encontrado"));
    }
}
