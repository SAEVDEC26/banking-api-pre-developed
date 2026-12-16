package gt.edu.cunoc.banking.customers.usecases.list.core;

import gt.edu.cunoc.banking.customers.core.port.out.ICustomerQueryRepository;
import gt.edu.cunoc.banking.customers.core.readmodel.CustomerPage;
import gt.edu.cunoc.banking.customers.core.readmodel.CustomerSearchFilter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListCustomersUseCase {
    private final ICustomerQueryRepository customers;

    public ListCustomersUseCase(ICustomerQueryRepository customers) {
        this.customers = customers;
    }

    @Transactional(readOnly = true)
    public CustomerPage execute(ListCustomersQuery query) {
        return customers.findDetails(new CustomerSearchFilter(
            query.name(), query.page(), query.size(), query.sortProperty(), query.ascending()));
    }
}
