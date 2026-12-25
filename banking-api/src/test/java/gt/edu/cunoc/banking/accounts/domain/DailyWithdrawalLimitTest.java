package gt.edu.cunoc.banking.accounts.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DailyWithdrawalLimitTest {

    private final DailyWithdrawalLimit limit = new DailyWithdrawalLimit(gtq("5000.00"));

    @Test
    void acceptsUpToTheExactLimit() {
        assertThatCode(() -> limit.requireWithin(gtq("4000.00"), gtq("1000.00"))).doesNotThrowAnyException();
    }

    @Test
    void rejectsOneCentMore() {
        assertThatThrownBy(() -> limit.requireWithin(gtq("4000.00"), gtq("1000.01")))
            .isInstanceOf(DailyWithdrawalLimitExceededException.class)
            .hasMessage("El retiro supera el límite diario de 5000.00 GTQ");
    }

    private static Money gtq(String amount) {
        return new Money(new BigDecimal(amount), Currency.GTQ);
    }
}
