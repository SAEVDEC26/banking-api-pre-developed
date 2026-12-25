package gt.edu.cunoc.banking.accounts.core.port.out;

import gt.edu.cunoc.banking.accounts.core.readmodel.AccountDetails;
import java.util.List;

public interface IAccountQueryRepository {

    List<AccountDetails> findAllByCustomerId(Long customerId);

    boolean existsById(Long id);
}
