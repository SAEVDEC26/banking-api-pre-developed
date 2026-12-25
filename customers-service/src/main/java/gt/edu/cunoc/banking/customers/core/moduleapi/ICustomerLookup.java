package gt.edu.cunoc.banking.customers.core.moduleapi;

import java.util.Optional;

// Única puerta de entrada de otros módulos (accounts) y de las composiciones hacia customers.
public interface ICustomerLookup {
    boolean existsById(Long id);

    Optional<CustomerSummary> findSummaryById(Long id);
}
