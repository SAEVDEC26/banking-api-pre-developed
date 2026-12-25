package gt.edu.cunoc.banking.accounts.infrastructure.internalapi;

import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountSummary;
import gt.edu.cunoc.banking.accounts.core.moduleapi.IAccountLookup;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// IAccountLookup por HTTP, solo para otros servicios. El Gateway no publica /internal/**.
@RestController
class InternalAccountsEndpoint {

    private final IAccountLookup accounts;

    InternalAccountsEndpoint(IAccountLookup accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/internal/v1/accounts")
    List<AccountSummary> findByCustomer(@RequestParam Long customerId) {
        return accounts.findSummariesByCustomerId(customerId);
    }
}
