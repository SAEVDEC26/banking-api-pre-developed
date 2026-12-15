package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import gt.edu.cunoc.banking.accounts.core.readmodel.AccountDetails;
import gt.edu.cunoc.banking.accounts.domain.Account;
import gt.edu.cunoc.banking.accounts.domain.Money;
import gt.edu.cunoc.banking.customers.infrastructure.persistence.CustomerJpaEntity;

// Traduce entre el dominio, la entidad JPA y el modelo de lectura (Money ⇄ BigDecimal).
final class AccountPersistenceMapper {
    private AccountPersistenceMapper() { }

    static AccountJpaEntity toEntity(Account account, CustomerJpaEntity customer) {
        return new AccountJpaEntity(account.getId(), customer,
            account.getType(), account.getBalance().amount());
    }

    // getId() de la referencia perezosa no inicializa el proxy del cliente.
    static Account toDomain(AccountJpaEntity entity) {
        return new Account(entity.getId(), entity.getCustomer().getId(),
            entity.getType(), new Money(entity.getBalance()));
    }

    static AccountDetails toDetails(AccountJpaEntity entity) {
        return new AccountDetails(entity.getId(), entity.getCustomer().getId(),
            entity.getType(), entity.getBalance());
    }
}
