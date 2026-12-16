package gt.edu.cunoc.banking.accounts.usecases.listbycustomer.core;

import gt.edu.cunoc.banking.accounts.core.readmodel.AccountDetails;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountQueryRepository;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerLookup;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListAccountsByCustomerUseCase {
    private final IAccountQueryRepository accounts;
    private final ICustomerLookup customers;

    public ListAccountsByCustomerUseCase(IAccountQueryRepository accounts, ICustomerLookup customers) {
        this.accounts = accounts;
        this.customers = customers;
    }

    @Transactional(readOnly = true)
    public List<AccountDetails> execute(ListAccountsByCustomerQuery query) {
        if (!customers.existsById(query.customerId())) {
            throw new CustomerNotFoundException("Cliente no encontrado");
        }
        return accounts.findAllByCustomerId(query.customerId());
    }
}
