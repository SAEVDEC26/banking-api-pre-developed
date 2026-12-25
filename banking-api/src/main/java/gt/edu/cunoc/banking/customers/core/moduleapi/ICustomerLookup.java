package gt.edu.cunoc.banking.customers.core.moduleapi;

import java.util.Optional;

// Lo que las composiciones necesitan saber de un cliente.
public interface ICustomerLookup {
    Optional<CustomerSummary> findSummaryById(Long id);
}
