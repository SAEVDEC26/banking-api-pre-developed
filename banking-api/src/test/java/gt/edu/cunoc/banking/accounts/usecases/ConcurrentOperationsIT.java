package gt.edu.cunoc.banking.accounts.usecases;

import static org.assertj.core.api.Assertions.assertThat;

import gt.edu.cunoc.banking.TestcontainersConfiguration;
import gt.edu.cunoc.banking.accounts.usecases.transfer.core.TransferCommand;
import gt.edu.cunoc.banking.accounts.usecases.transfer.core.TransferUseCase;
import gt.edu.cunoc.banking.accounts.usecases.withdraw.core.WithdrawCommand;
import gt.edu.cunoc.banking.accounts.usecases.withdraw.core.WithdrawUseCase;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

// Operaciones simultáneas sobre la misma cuenta, en PostgreSQL real: H2 no reproduce su concurrencia.
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ConcurrentOperationsIT {

    @Autowired
    private WithdrawUseCase withdraw;

    @Autowired
    private TransferUseCase transfer;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void simultaneousWithdrawalsNeverSpendTheSameMoneyTwice() throws Exception {
        long account = accountWith("100.00");

        List<Boolean> applied = runTogether(8, n -> {
            withdraw.execute(new WithdrawCommand(account, new BigDecimal("100.00"), "simultaneo-" + n));
        });

        assertThat(applied).filteredOn(ok -> ok).hasSize(1);
        assertThat(balanceOf(account)).isEqualByComparingTo("0.00");
    }

    @Test
    void transfersInOppositeDirectionsNeitherLoseMoneyNorDeadlock() throws Exception {
        long a = accountWith("500.00");
        long b = accountWith("500.00");

        List<Boolean> applied = runTogether(8, n -> {
            boolean forward = n % 2 == 0;
            transfer.execute(new TransferCommand(forward ? a : b, forward ? b : a, new BigDecimal("10.00")));
        });

        assertThat(applied).containsOnly(true);
        assertThat(balanceOf(a)).isEqualByComparingTo("500.00");
        assertThat(balanceOf(b)).isEqualByComparingTo("500.00");
    }

    // Todas las tareas esperan la misma señal, para que de verdad coincidan. true: terminó sin excepción.
    private static List<Boolean> runTogether(int tasks, Consumer<Integer> task) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(tasks)) {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < tasks; i++) {
                int n = i;
                results.add(pool.submit(() -> {
                    start.await();
                    try {
                        task.accept(n);
                        return true;
                    } catch (RuntimeException rejected) {
                        return false;
                    }
                }));
            }
            start.countDown();
            List<Boolean> outcomes = new ArrayList<>();
            for (Future<Boolean> result : results) {
                outcomes.add(result.get(30, TimeUnit.SECONDS));
            }
            return outcomes;
        }
    }

    private long accountWith(String balance) {
        return jdbc.sql("""
                INSERT INTO accounts (customer_id, account_type, balance, currency)
                VALUES (901, 'SAVINGS', :balance, 'GTQ') RETURNING id
                """).param("balance", new BigDecimal(balance)).query(Long.class).single();
    }

    private BigDecimal balanceOf(long account) {
        return jdbc.sql("SELECT balance FROM accounts WHERE id = :id").param("id", account)
            .query(BigDecimal.class).single();
    }
}
