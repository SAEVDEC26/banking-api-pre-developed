package gt.edu.cunoc.banking.accounts.usecases.listbycustomer.core;

import gt.edu.cunoc.banking.accounts.core.readmodel.AccountDetails;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountQueryRepository;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerLookup;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ListAccountsByCustomerUseCase {
    private final IAccountQueryRepository accounts;
    private final ICustomerLookup customers;

    public ListAccountsByCustomerUseCase(IAccountQueryRepository accounts, ICustomerLookup customers) {
        this.accounts = accounts;
        this.customers = customers;
    }

    // Si hay cuentas, el cliente existe: solo se pregunta a customers cuando la lista está vacía.
    public List<AccountDetails> execute(ListAccountsByCustomerQuery query) {
        List<AccountDetails> found = accounts.findAllByCustomerId(query.customerId());
        if (found.isEmpty() && !customers.existsById(query.customerId())) {
            throw new CustomerNotFoundException("Cliente no encontrado");
        }
        return found;
    }
}
