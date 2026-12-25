package gt.edu.cunoc.banking;

import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountSummary;
import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountsUnavailableException;
import gt.edu.cunoc.banking.accounts.core.moduleapi.IAccountLookup;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

// Doble de accounts-service para las pruebas (ver FakeCustomers).
@Primary
@Component
public class FakeAccounts implements IAccountLookup {

    private final Map<Long, List<AccountSummary>> byCustomer = new ConcurrentHashMap<>();
    private volatile boolean available = true;

    public void open(Long customerId, AccountSummary account) {
        byCustomer.computeIfAbsent(customerId, id -> new CopyOnWriteArrayList<>()).add(account);
    }

    // Simula que accounts-service no responde.
    public void setAvailable(boolean available) {
        this.available = available;
    }

    @Override
    public List<AccountSummary> findSummariesByCustomerId(Long customerId) {
        if (!available) {
            throw new AccountsUnavailableException();
        }
        return byCustomer.getOrDefault(customerId, List.of());
    }
}
