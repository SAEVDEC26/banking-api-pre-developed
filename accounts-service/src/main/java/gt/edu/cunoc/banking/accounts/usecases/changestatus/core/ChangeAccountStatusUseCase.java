package gt.edu.cunoc.banking.accounts.usecases.changestatus.core;

import gt.edu.cunoc.banking.accounts.core.exception.AccountNotFoundException;
import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountStatusChanged;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountRepository;
import gt.edu.cunoc.banking.accounts.domain.Account;
import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "cambiar el estado de la cuenta". Pedir el estado que ya tiene no hace nada ni publica eventos.
@Service
public class ChangeAccountStatusUseCase {

    private final IAccountRepository accounts;
    private final ApplicationEventPublisher events;

    public ChangeAccountStatusUseCase(IAccountRepository accounts, ApplicationEventPublisher events) {
        this.accounts = accounts;
        this.events = events;
    }

    @Transactional
    public ChangeAccountStatusResult execute(ChangeAccountStatusCommand command) {
        Account account = accounts.findByIdForUpdate(command.accountId())
            .orElseThrow(AccountNotFoundException::new);
        if (account.changeStatus(command.status())) {
            accounts.save(account);
            events.publishEvent(new AccountStatusChanged(account.getId(), account.getCustomerId(),
                account.getStatus().name(), Instant.now()));
        }
        return new ChangeAccountStatusResult(account.getId(), account.getStatus());
    }
}
