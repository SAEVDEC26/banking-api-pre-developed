package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import gt.edu.cunoc.banking.accounts.core.readmodel.AccountDetails;
import gt.edu.cunoc.banking.accounts.domain.Account;
import gt.edu.cunoc.banking.accounts.domain.Money;

// Traduce entre el dominio, la entidad JPA y el modelo de lectura (Money ⇄ BigDecimal).
final class AccountPersistenceMapper {
    private AccountPersistenceMapper() { }

    static AccountJpaEntity toEntity(Account account) {
        return new AccountJpaEntity(account.getId(), account.getCustomerId(),
            account.getType(), account.getBalance().amount(), account.getHeld().amount(),
            account.getCurrency(), account.getStatus());
    }

    static Account toDomain(AccountJpaEntity entity) {
        return new Account(entity.getId(), entity.getCustomerId(),
            entity.getType(), new Money(entity.getBalance(), entity.getCurrency()),
            new Money(entity.getHeld(), entity.getCurrency()), entity.getStatus());
    }

    static AccountDetails toDetails(AccountJpaEntity entity) {
        return new AccountDetails(entity.getId(), entity.getCustomerId(),
            entity.getType(), entity.getBalance(), entity.getBalance().subtract(entity.getHeld()), entity.getCurrency(), entity.getStatus());
    }
}
