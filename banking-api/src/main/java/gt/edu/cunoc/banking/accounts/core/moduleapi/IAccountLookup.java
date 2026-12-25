package gt.edu.cunoc.banking.accounts.core.moduleapi;

import java.util.List;

// Contrato que accounts publica para quien está fuera del módulo (por ejemplo, una composición).
public interface IAccountLookup {
    List<AccountSummary> findSummariesByCustomerId(Long customerId);
}
