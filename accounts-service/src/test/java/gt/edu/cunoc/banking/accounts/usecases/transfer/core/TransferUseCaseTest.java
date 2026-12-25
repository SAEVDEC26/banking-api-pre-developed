package gt.edu.cunoc.banking.accounts.usecases.transfer.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gt.edu.cunoc.banking.accounts.core.port.out.IAccountRepository;
import gt.edu.cunoc.banking.accounts.core.port.out.IMovementRepository;
import gt.edu.cunoc.banking.accounts.domain.Account;
import gt.edu.cunoc.banking.accounts.domain.AccountStatus;
import gt.edu.cunoc.banking.accounts.domain.AccountType;
import gt.edu.cunoc.banking.accounts.domain.AmountTooSmallToConvertException;
import gt.edu.cunoc.banking.accounts.domain.Currency;
import gt.edu.cunoc.banking.accounts.domain.ExchangeRate;
import gt.edu.cunoc.banking.accounts.domain.Money;
import gt.edu.cunoc.banking.accounts.domain.Movement;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.support.TransactionOperations;

// Prueba unitaria: sin Spring, sin base de datos y sin HTTP. El proveedor de tipo de cambio es un doble.
class TransferUseCaseTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);

    private final FakeAccountRepository accounts = new FakeAccountRepository();
    private final List<Movement> movements = new ArrayList<>();
    private final FakeExchangeRateProvider exchangeRates = new FakeExchangeRateProvider();
    private final List<Object> events = new ArrayList<>();
    private final TransferUseCase useCase = new TransferUseCase(accounts, this::recordMovement, exchangeRates,
        events::add, TransactionOperations.withoutTransaction());

    @Test
    void sameCurrencyDoesNotAskForAnExchangeRate() {
        accounts.add(account(1L, "500.00", Currency.GTQ));
        accounts.add(account(2L, "0.00", Currency.GTQ));

        TransferResult result = useCase.execute(new TransferCommand(1L, 2L, new BigDecimal("120.50")));

        assertThat(exchangeRates.calls).isZero();
        assertThat(result.creditedAmount()).isEqualByComparingTo("120.50");
        assertThat(result.exchangeRate()).isNull();
        assertThat(movements).extracting(Movement::getExchangeRate).containsOnlyNulls();
    }

    @Test
    void convertsToTheTargetCurrencyAndRecordsTheRate() {
        accounts.add(account(1L, "1000.00", Currency.GTQ));
        accounts.add(account(2L, "0.00", Currency.USD));
        exchangeRates.rate = new BigDecimal("0.1309");

        TransferResult result = useCase.execute(new TransferCommand(1L, 2L, new BigDecimal("100.00")));

        assertThat(result.amount()).isEqualByComparingTo("100.00");
        assertThat(result.currency()).isEqualTo(Currency.GTQ);
        assertThat(result.creditedAmount()).isEqualByComparingTo("13.09");
        assertThat(result.creditedCurrency()).isEqualTo(Currency.USD);
        assertThat(accounts.byId.get(1L).getBalance()).isEqualTo(money("900.00", Currency.GTQ));
        assertThat(accounts.byId.get(2L).getBalance()).isEqualTo(money("13.09", Currency.USD));
        assertThat(movements).extracting(Movement::getExchangeRate)
            .containsExactly(new BigDecimal("0.1309"), new BigDecimal("0.1309"));
        assertThat(events).hasSize(1);
    }

    @Test
    void roundsTiesToTheEvenCent() {
        accounts.add(account(1L, "10.00", Currency.USD));
        accounts.add(account(2L, "0.00", Currency.GTQ));
        exchangeRates.rate = new BigDecimal("0.125");   // 1.00 × 0.125 = 0.125: empate exacto

        TransferResult result = useCase.execute(new TransferCommand(1L, 2L, new BigDecimal("1.00")));

        assertThat(result.creditedAmount()).isEqualByComparingTo("0.12");   // HALF_UP daría 0.13
    }

    @Test
    void rejectsAnAmountThatConvertsToZero() {
        accounts.add(account(1L, "10.00", Currency.GTQ));
        accounts.add(account(2L, "0.00", Currency.USD));
        exchangeRates.rate = new BigDecimal("0.1309");

        assertThatThrownBy(() -> useCase.execute(new TransferCommand(1L, 2L, new BigDecimal("0.01"))))
            .isInstanceOf(AmountTooSmallToConvertException.class);
        assertThat(movements).isEmpty();
    }

    @Test
    void unavailableExchangeRateChangesNothing() {
        accounts.add(account(1L, "500.00", Currency.GTQ));
        accounts.add(account(2L, "0.00", Currency.USD));
        exchangeRates.available = false;

        assertThatThrownBy(() -> useCase.execute(new TransferCommand(1L, 2L, new BigDecimal("100.00"))))
            .isInstanceOf(ExchangeRateUnavailableException.class);
        assertThat(accounts.byId.get(1L).getBalance()).isEqualTo(money("500.00", Currency.GTQ));
        assertThat(movements).isEmpty();
        assertThat(events).isEmpty();
    }

    private Movement recordMovement(Movement movement) {
        movements.add(movement);
        return movement;
    }

    private static Account account(Long id, String balance, Currency currency) {
        return new Account(id, 10L + id, AccountType.SAVINGS, money(balance, currency), AccountStatus.ACTIVE);
    }

    private static Money money(String amount, Currency currency) {
        return new Money(new BigDecimal(amount), currency);
    }

    private static final class FakeAccountRepository implements IAccountRepository {
        private final Map<Long, Account> byId = new HashMap<>();

        void add(Account account) {
            byId.put(account.getId(), account);
        }

        @Override
        public Account save(Account account) {
            byId.put(account.getId(), account);
            return account;
        }

        // Devuelve una copia, como lo haría la base: los cambios solo cuentan si se guardan.
        @Override
        public Optional<Account> findById(Long id) {
            return Optional.ofNullable(byId.get(id)).map(a ->
                new Account(a.getId(), a.getCustomerId(), a.getType(), a.getBalance(), a.getStatus()));
        }

        @Override
        public Optional<Account> findByIdForUpdate(Long id) {
            return findById(id);
        }
    }

    private static final class FakeExchangeRateProvider implements IExchangeRateProvider {
        private BigDecimal rate = BigDecimal.ONE;
        private boolean available = true;
        private int calls;

        @Override
        public ExchangeRate currentRate(Currency from, Currency to) {
            calls++;
            if (!available) {
                throw new ExchangeRateUnavailableException();
            }
            return new ExchangeRate(from, to, rate, TODAY);
        }
    }
}
