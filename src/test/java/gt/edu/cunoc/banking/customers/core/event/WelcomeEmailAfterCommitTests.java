package gt.edu.cunoc.banking.customers.core.event;

import static org.assertj.core.api.Assertions.assertThat;

import gt.edu.cunoc.banking.customers.usecases.create.core.CreateCustomerCommand;
import gt.edu.cunoc.banking.customers.usecases.create.core.CreateCustomerUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class WelcomeEmailAfterCommitTests {

    @Autowired
    private CreateCustomerUseCase createCustomer;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void sendsWelcomeEmailAfterRegistrationCommits(CapturedOutput output) {
        createCustomer.execute(new CreateCustomerCommand("Ana Commit", "ana.commit@example.test"));

        assertThat(output).contains("[EMAIL SIMULADO] Bienvenida a ana.commit@example.test");
    }

    @Test
    void doesNotSendWelcomeEmailWhenRegistrationRollsBack(CapturedOutput output) {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(status -> {
            createCustomer.execute(new CreateCustomerCommand("Luis Rollback", "luis.rollback@example.test"));
            status.setRollbackOnly();
        });

        assertThat(output).doesNotContain("Bienvenida a luis.rollback@example.test");
    }
}
