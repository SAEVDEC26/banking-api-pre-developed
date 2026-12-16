package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountSummary;
import gt.edu.cunoc.banking.accounts.core.moduleapi.IAccountLookup;
import gt.edu.cunoc.banking.accounts.core.readmodel.AccountDetails;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountQueryRepository;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountRepository;
import gt.edu.cunoc.banking.accounts.domain.Account;
import gt.edu.cunoc.banking.customers.infrastructure.persistence.CustomerJpaEntity;
import gt.edu.cunoc.banking.customers.infrastructure.persistence.CustomerJpaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Adaptador de salida: implementa los puertos de cuentas con Spring Data JPA.
@Component
class AccountPersistenceAdapter implements IAccountRepository, IAccountQueryRepository, IAccountLookup {
    private final AccountJpaRepository accounts;
    private final CustomerJpaRepository customers;

    AccountPersistenceAdapter(AccountJpaRepository accounts, CustomerJpaRepository customers) {
        this.accounts = accounts;
        this.customers = customers;
    }

    @Override
    @Transactional
    public Account save(Account account) {
        CustomerJpaEntity customer = customers.getReferenceById(account.getCustomerId());
        AccountJpaEntity saved = accounts.save(AccountPersistenceMapper.toEntity(account, customer));
        return AccountPersistenceMapper.toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Account> findById(Long id) {
        return accounts.findById(id).map(AccountPersistenceMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return accounts.existsById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountDetails> findAllByCustomerId(Long customerId) {
        return accounts.findAllByCustomer_IdOrderByIdAsc(customerId).stream()
            .map(AccountPersistenceMapper::toDetails)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountSummary> findSummariesByCustomerId(Long customerId) {
        return accounts.findAllByCustomer_IdOrderByIdAsc(customerId).stream()
            .map(e -> new AccountSummary(e.getId(), e.getType().name(), e.getBalance()))
            .toList();
    }
}
