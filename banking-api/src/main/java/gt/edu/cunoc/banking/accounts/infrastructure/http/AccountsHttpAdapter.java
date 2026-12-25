package gt.edu.cunoc.banking.accounts.infrastructure.http;

import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountSummary;
import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountsUnavailableException;
import gt.edu.cunoc.banking.accounts.core.moduleapi.IAccountLookup;
import java.util.List;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

@Component
class AccountsHttpAdapter implements IAccountLookup {

    private static final Logger log = LoggerFactory.getLogger(AccountsHttpAdapter.class);

    private static final String SERVICE = "accounts-service";

    private final IAccountsClient client;

    AccountsHttpAdapter(IAccountsClient client) {
        this.client = client;
    }

    @Override
    @Retry(name = SERVICE, fallbackMethod = "circuitOpen")
    @CircuitBreaker(name = SERVICE)
    public List<AccountSummary> findSummariesByCustomerId(Long customerId) {
        try {
            return client.findByCustomer(customerId);
        } catch (RestClientException | IllegalStateException failure) {   // IllegalState: sin instancias en Eureka
            log.warn("accounts-service no respondió: {}", failure.getMessage());
            throw new AccountsUnavailableException();
        }
    }

    private List<AccountSummary> circuitOpen(Long customerId, CallNotPermittedException open) {
        throw new AccountsUnavailableException();
    }
}
