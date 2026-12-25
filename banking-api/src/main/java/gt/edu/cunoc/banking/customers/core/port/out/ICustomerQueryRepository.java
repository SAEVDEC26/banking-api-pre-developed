package gt.edu.cunoc.banking.customers.core.port.out;

import gt.edu.cunoc.banking.customers.core.readmodel.CustomerDetails;
import gt.edu.cunoc.banking.customers.core.readmodel.CustomerPage;
import gt.edu.cunoc.banking.customers.core.readmodel.CustomerSearchFilter;

import java.util.Optional;

public interface ICustomerQueryRepository {

    Optional<CustomerDetails> findDetailsById(Long id);

    CustomerPage findDetails(CustomerSearchFilter search);
}
