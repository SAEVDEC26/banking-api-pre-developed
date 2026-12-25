package gt.edu.cunoc.banking;

import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountSummary;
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

    public void open(Long customerId, AccountSummary account) {
        byCustomer.computeIfAbsent(customerId, id -> new CopyOnWriteArrayList<>()).add(account);
    }

    @Override
    public List<AccountSummary> findSummariesByCustomerId(Long customerId) {
        return byCustomer.getOrDefault(customerId, List.of());
    }
}
