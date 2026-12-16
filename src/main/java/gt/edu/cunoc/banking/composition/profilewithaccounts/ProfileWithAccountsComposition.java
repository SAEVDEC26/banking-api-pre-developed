package gt.edu.cunoc.banking.composition.profilewithaccounts;

import gt.edu.cunoc.banking.accounts.core.moduleapi.IAccountLookup;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerSummary;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerLookup;
import gt.edu.cunoc.banking.customers.core.exception.CustomerNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Composición de consultas: no es un módulo. Vive fuera de customers y accounts, solo usa lo que
// cada uno publica en application/api y une las dos respuestas. Ningún módulo depende de ella.
// Si con el tiempo aparecen más consultas de este tipo, puede crecer hasta un módulo de reportería.
@Service
public class ProfileWithAccountsComposition {
    private final ICustomerLookup customers;
    private final IAccountLookup accounts;

    public ProfileWithAccountsComposition(ICustomerLookup customers, IAccountLookup accounts) {
        this.customers = customers;
        this.accounts = accounts;
    }

    // Una sola transacción de lectura: las dos consultas ven el mismo estado de la base de datos.
    @Transactional(readOnly = true)
    public ProfileWithAccountsResult execute(ProfileWithAccountsQuery query) {
        CustomerSummary customer = customers.findSummaryById(query.customerId())
            .orElseThrow(() -> new CustomerNotFoundException("Cliente no encontrado"));
        return new ProfileWithAccountsResult(customer, accounts.findSummariesByCustomerId(customer.id()));
    }
}
