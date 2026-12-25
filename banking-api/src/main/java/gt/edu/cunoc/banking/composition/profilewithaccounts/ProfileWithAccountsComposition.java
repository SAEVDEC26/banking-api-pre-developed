package gt.edu.cunoc.banking.composition.profilewithaccounts;

import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountsUnavailableException;
import gt.edu.cunoc.banking.accounts.core.moduleapi.IAccountLookup;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerSummary;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerLookup;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;

// Composición de consultas: no es un módulo. Vive fuera de customers y accounts, solo usa lo que
// cada uno publica en core/moduleapi y une las dos respuestas. Ningún módulo depende de ella.
// Si con el tiempo aparecen más consultas de este tipo, puede crecer hasta un módulo de reportería.
@Service
public class ProfileWithAccountsComposition {
    private final ICustomerLookup customers;
    private final IAccountLookup accounts;

    public ProfileWithAccountsComposition(ICustomerLookup customers, IAccountLookup accounts) {
        this.customers = customers;
        this.accounts = accounts;
    }

    // Sin cliente no hay perfil, pero sin cuentas sí: si accounts-service no responde, se devuelve lo que hay y se
    // avisa. Nunca una lista vacía sin aviso: parecería que el cliente no tiene cuentas.
    public ProfileWithAccountsResult execute(ProfileWithAccountsQuery query) {
        CustomerSummary customer = customers.findSummaryById(query.customerId())
            .orElseThrow(() -> new CustomerNotFoundException("Cliente no encontrado"));
        try {
            return new ProfileWithAccountsResult(customer, accounts.findSummariesByCustomerId(customer.id()), true);
        } catch (AccountsUnavailableException unavailable) {
            return new ProfileWithAccountsResult(customer, List.of(), false);
        }
    }
}
