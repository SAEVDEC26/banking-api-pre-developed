package gt.edu.cunoc.banking.notifications.core.event;

import static org.assertj.core.api.Assertions.assertThat;

import gt.edu.cunoc.banking.accounts.domain.AccountType;
import gt.edu.cunoc.banking.accounts.domain.Currency;
import gt.edu.cunoc.banking.accounts.usecases.open.core.OpenAccountCommand;
import gt.edu.cunoc.banking.accounts.usecases.open.core.OpenAccountUseCase;
import gt.edu.cunoc.banking.accounts.usecases.transfer.core.TransferCommand;
import gt.edu.cunoc.banking.accounts.usecases.transfer.core.TransferUseCase;
import gt.edu.cunoc.banking.customers.usecases.create.core.CreateCustomerCommand;
import gt.edu.cunoc.banking.customers.usecases.create.core.CreateCustomerUseCase;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class NotificationAfterCommitIT {

    @Autowired
    private CreateCustomerUseCase createCustomer;

    @Autowired
    private OpenAccountUseCase openAccount;

    @Autowired
    private TransferUseCase transfer;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void sendsWelcomeEmailAfterRegistrationCommitsAndRecordsIt(CapturedOutput output) {
        createCustomer.execute(new CreateCustomerCommand("Ana Commit", "ana.commit@example.test"));

        assertThat(output).contains("[EMAIL SIMULADO] Bienvenida a a***@example.test");
        assertThat(statusesOf("ana.commit@example.test", "BIENVENIDA")).containsExactly("ENVIADA");
    }

    @Test
    void doesNotSendWelcomeEmailWhenRegistrationRollsBack(CapturedOutput output) {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(status -> {
            createCustomer.execute(new CreateCustomerCommand("Luis Rollback", "luis.rollback@example.test"));
            status.setRollbackOnly();
        });

        assertThat(output).doesNotContain("Bienvenida a luis.rollback@example.test");
        assertThat(statusesOf("luis.rollback@example.test", "BIENVENIDA")).isEmpty();
    }

    @Test
    void recordsTransferNotificationForSourceHolder(CapturedOutput output) {
        long source = accountWithBalance("Eva Origen", "eva.origen@example.test", "200.00");
        long target = accountWithBalance("Raul Destino", "raul.destino@example.test", "0.00");

        transfer.execute(new TransferCommand(source, target, new BigDecimal("75.00")));

        assertThat(output).contains("[EMAIL SIMULADO] Transferencia realizada a e***@example.test");
        assertThat(statusesOf("eva.origen@example.test", "TRANSFERENCIA")).containsExactly("ENVIADA");
        assertThat(statusesOf("raul.destino@example.test", "TRANSFERENCIA")).isEmpty();
    }

    private long accountWithBalance(String name, String email, String balance) {
        Long customerId = createCustomer.execute(new CreateCustomerCommand(name, email)).id();
        Long accountId = openAccount.execute(new OpenAccountCommand(customerId, AccountType.SAVINGS, Currency.GTQ)).id();
        jdbc.sql("UPDATE accounts SET balance = :balance WHERE id = :id")
            .param("balance", new BigDecimal(balance)).param("id", accountId).update();
        return accountId;
    }

    private List<String> statusesOf(String recipient, String kind) {
        return jdbc.sql("SELECT status FROM notifications WHERE recipient = :to AND kind = :kind")
            .param("to", recipient).param("kind", kind).query(String.class).list();
    }
}
