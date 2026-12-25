package gt.edu.cunoc.banking.accounts.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class AccountTest {

    private static final Money TEN = new Money(BigDecimal.TEN, Currency.GTQ);

    private final Account account = new Account(1L, AccountType.SAVINGS, Currency.GTQ);

    @Test
    void aBlockedAccountRejectsOperationsUntilItIsReactivated() {
        account.changeStatus(AccountStatus.BLOCKED);

        assertThatThrownBy(() -> account.deposit(TEN)).isInstanceOf(AccountNotActiveException.class)
            .hasMessage("La cuenta está bloqueada");

        account.changeStatus(AccountStatus.ACTIVE);
        account.deposit(TEN);
        assertThat(account.getBalance()).isEqualTo(TEN);
    }

    @Test
    void onlyAnEmptyAccountCanBeClosed() {
        account.deposit(TEN);

        assertThatThrownBy(() -> account.changeStatus(AccountStatus.CLOSED))
            .isInstanceOf(AccountNotEmptyException.class);

        account.withdraw(TEN);
        assertThat(account.changeStatus(AccountStatus.CLOSED)).isTrue();
    }

    @Test
    void aClosedAccountIsFinal() {
        account.changeStatus(AccountStatus.CLOSED);

        assertThat(account.changeStatus(AccountStatus.CLOSED)).isFalse();
        assertThatThrownBy(() -> account.changeStatus(AccountStatus.ACTIVE))
            .isInstanceOf(AccountNotActiveException.class).hasMessage("La cuenta está cerrada");
    }
}
