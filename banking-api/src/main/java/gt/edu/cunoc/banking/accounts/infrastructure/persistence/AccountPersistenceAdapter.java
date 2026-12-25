package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountSummary;
import gt.edu.cunoc.banking.accounts.core.moduleapi.IAccountLookup;
import gt.edu.cunoc.banking.accounts.core.readmodel.AccountDetails;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountQueryRepository;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountRepository;
import gt.edu.cunoc.banking.accounts.domain.Account;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// Adaptador de salida: implementa los puertos de cuentas con Spring Data JPA.
@Component
class AccountPersistenceAdapter implements IAccountRepository, IAccountQueryRepository, IAccountLookup {
    private final AccountJpaRepository accounts;

    AccountPersistenceAdapter(AccountJpaRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    @Transactional
    public Account save(Account account) {
        AccountJpaEntity saved = accounts.save(AccountPersistenceMapper.toEntity(account));
        return AccountPersistenceMapper.toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Account> findById(Long id) {
        return accounts.findById(id).map(AccountPersistenceMapper::toDomain);
    }

    // MANDATORY: fuera de una transacción el bloqueo se soltaría de inmediato.
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Account> findByIdForUpdate(Long id) {
        return accounts.findByIdForUpdate(id).map(AccountPersistenceMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return accounts.existsById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountDetails> findAllByCustomerId(Long customerId) {
        return accounts.findAllByCustomerIdOrderByIdAsc(customerId).stream()
            .map(AccountPersistenceMapper::toDetails)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountSummary> findSummariesByCustomerId(Long customerId) {
        return accounts.findAllByCustomerIdOrderByIdAsc(customerId).stream()
            .map(e -> new AccountSummary(e.getId(), e.getType().name(), e.getBalance(),
                e.getCurrency().name(), e.getStatus().name()))
            .toList();
    }
}
