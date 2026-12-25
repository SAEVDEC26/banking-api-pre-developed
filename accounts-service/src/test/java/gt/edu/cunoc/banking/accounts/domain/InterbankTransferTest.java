package gt.edu.cunoc.banking.accounts.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class InterbankTransferTest {

    private static final Instant NOW = Instant.parse("2026-12-25T12:00:00Z");
    private static final Money AMOUNT = new Money(new BigDecimal("500"), Currency.GTQ);

    private final Account account =
        new Account(1L, 1L, AccountType.SAVINGS, new Money(new BigDecimal("1000"), Currency.GTQ), AccountStatus.ACTIVE);
    private final InterbankTransfer transfer =
        new InterbankTransfer(account, "BANCOX", "1234567890", AMOUNT, "clave-0001", NOW);

    @Test
    void heldMoneyCannotBeUsedTwice() {
        account.hold(AMOUNT);

        assertThat(account.getBalance().amount()).isEqualByComparingTo("1000");
        assertThat(account.getAvailable().amount()).isEqualByComparingTo("500");
        assertThatThrownBy(() -> account.withdraw(new Money(new BigDecimal("500.01"), Currency.GTQ)))
            .isInstanceOf(InsufficientFundsException.class);
        assertThatThrownBy(() -> account.hold(new Money(new BigDecimal("500.01"), Currency.GTQ)))
            .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    void onlyTheFirstAnswerCounts() {
        assertThat(transfer.answered(true, null, NOW)).isTrue();
        assertThat(transfer.answered(false, "tarde", NOW)).isFalse();

        assertThat(transfer.getStatus()).isEqualTo(InterbankTransferStatus.SENT);
        assertThat(transfer.cancelled(NOW)).isFalse();   // aceptada: ya no se compensa
        assertThat(transfer.completed(NOW)).isTrue();
        assertThat(transfer.completed(NOW)).isFalse();
    }

    @Test
    void aLateAnswerResolvesAReview() {
        assertThat(transfer.unanswered(NOW)).isTrue();
        assertThat(transfer.completed(NOW)).isFalse();

        assertThat(transfer.answered(false, "La cuenta no existe", NOW)).isTrue();

        assertThat(transfer.getStatus()).isEqualTo(InterbankTransferStatus.COMPENSATING);
    }

    @Test
    void theLastStepGoesToReviewAfterFiveFailures() {
        transfer.answered(true, null, NOW);
        for (int i = 1; i < InterbankTransfer.MAX_FAILED_ATTEMPTS; i++) {
            assertThat(transfer.stepFailed(NOW)).isFalse();
        }

        assertThat(transfer.stepFailed(NOW)).isTrue();
        assertThat(transfer.getStatus()).isEqualTo(InterbankTransferStatus.UNDER_REVIEW);
        // Aceptada y en revisión: una respuesta contradictoria no puede liberar los fondos.
        assertThat(transfer.answered(false, "contradictoria", NOW)).isFalse();
    }
}
