package gt.edu.cunoc.banking.accounts.core.port.out;

import gt.edu.cunoc.banking.accounts.domain.Account;
import java.util.Optional;

public interface IAccountRepository {

    Account save(Account account);

    Optional<Account> findById(Long id);

    // Para cambiar la cuenta: la bloquea hasta el final de la transacción. Otra operación sobre la misma
    // cuenta espera y después lee el saldo ya actualizado. Con dos cuentas, bloquear siempre primero la de
    // menor id: así dos transferencias en sentidos opuestos no se esperan mutuamente.
    Optional<Account> findByIdForUpdate(Long id);
}
