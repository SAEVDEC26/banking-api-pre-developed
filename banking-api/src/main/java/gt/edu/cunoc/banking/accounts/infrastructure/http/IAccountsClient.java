package gt.edu.cunoc.banking.accounts.infrastructure.http;

import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountSummary;
import java.util.List;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange("/internal/v1/accounts")
interface IAccountsClient {

    @GetExchange
    List<AccountSummary> findByCustomer(@RequestParam Long customerId);
}
