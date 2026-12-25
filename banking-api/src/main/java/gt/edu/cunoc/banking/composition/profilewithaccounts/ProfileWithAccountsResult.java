package gt.edu.cunoc.banking.composition.profilewithaccounts;

import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountSummary;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerSummary;
import java.util.List;

public record ProfileWithAccountsResult(CustomerSummary customer, List<AccountSummary> accounts,
        boolean accountsAvailable) {
}
