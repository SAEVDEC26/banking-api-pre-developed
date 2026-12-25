package gt.edu.cunoc.banking.accounts.usecases.open.core;

import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountOpened;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountRepository;
import gt.edu.cunoc.banking.accounts.domain.Account;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerLookup;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerNotFoundException;
import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

// Caso de uso "abrir cuenta": consulta a customers solo mediante ICustomerLookup.
// Esa consulta puede ser una llamada HTTP: va antes y fuera de la transacción, como el tipo de cambio.
@Service
public class OpenAccountUseCase {
    private final IAccountRepository accounts;
    private final ICustomerLookup customers;
    private final ApplicationEventPublisher events;
    private final TransactionOperations transactions;

    public OpenAccountUseCase(IAccountRepository accounts, ICustomerLookup customers,
            ApplicationEventPublisher events, TransactionOperations transactions) {
        this.accounts = accounts;
        this.customers = customers;
        this.events = events;
        this.transactions = transactions;
    }

    public OpenAccountResult execute(OpenAccountCommand command) {
        if (!customers.existsById(command.customerId())) {
            throw new CustomerNotFoundException("Cliente no encontrado");
        }
        return transactions.execute(status -> open(command));
    }

    private OpenAccountResult open(OpenAccountCommand command) {
        Account saved = accounts.save(new Account(command.customerId(), command.type(), command.currency()));
        events.publishEvent(new AccountOpened(saved.getId(), saved.getCustomerId(), saved.getType().name(),
            saved.getCurrency().name(), Instant.now()));
        return new OpenAccountResult(saved.getId(), saved.getCustomerId(),
            saved.getType(), saved.getBalance().amount(), saved.getCurrency(), saved.getStatus());
    }
}
