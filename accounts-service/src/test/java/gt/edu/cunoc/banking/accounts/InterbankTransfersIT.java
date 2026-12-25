package gt.edu.cunoc.banking.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import gt.edu.cunoc.banking.TestTokens;
import gt.edu.cunoc.banking.accounts.usecases.settleinterbank.core.RecordBankAnswerUseCase;
import gt.edu.cunoc.banking.accounts.usecases.settleinterbank.core.SettleInterbankTransfersUseCase;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

// La SAGA vista desde accounts-service: la respuesta del otro banco se simula llamando al mismo caso de uso que
// usa el consumidor de RabbitMQ.
@SpringBootTest
@AutoConfigureMockMvc
class InterbankTransfersIT {

    private static final Duration TIMEOUT = Duration.ofMinutes(5);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private RecordBankAnswerUseCase recordAnswer;

    @Autowired
    private SettleInterbankTransfersUseCase settle;

    private long customer;
    private long account;

    @BeforeEach
    void openAccount() {
        customer = 10_000 + System.nanoTime() % 1_000_000;
        jdbc.sql("INSERT INTO accounts (customer_id, account_type, balance) VALUES (:customer, 'SAVINGS', 1000)")
            .param("customer", customer).update();
        account = jdbc.sql("SELECT MAX(id) FROM accounts WHERE customer_id = :customer")
            .param("customer", customer).query(Long.class).single();
    }

    @Test
    void anAcceptedTransferDebitsTheAccount() throws Exception {
        UUID id = request("500.00", newKey());
        assertThat(balanceAndHeld()).containsExactly("1000.00", "500.00");
        assertThat(events(id)).containsExactly("FundsHeld");

        recordAnswer.execute(id, true, null);
        assertThat(stateOf(id)).isEqualTo("SENT");
        settle.execute(TIMEOUT);
        settle.execute(TIMEOUT);   // repetir la tarea no descuenta otra vez

        assertThat(stateOf(id)).isEqualTo("COMPLETED");
        assertThat(balanceAndHeld()).containsExactly("500.00", "0.00");
        assertThat(events(id)).containsExactly("FundsHeld", "InterbankTransferCompleted");
        assertThat(jdbc.sql("SELECT COUNT(*) FROM movements WHERE transfer_id = :id AND movement_type = 'DEBIT'")
            .param("id", id).query(Long.class).single()).isEqualTo(1);
    }

    // Compensación: idempotente aunque la respuesta y la tarea se repitan.
    @Test
    void aRejectedTransferReleasesTheFundsOnce() throws Exception {
        UUID id = request("500.00", newKey());
        UUID other = request("200.00", newKey());   // otra retención: si se liberara dos veces, se notaría aquí

        recordAnswer.execute(id, false, "La cuenta de destino no existe");
        assertThat(stateOf(id)).isEqualTo("COMPENSATING");
        settle.execute(TIMEOUT);
        recordAnswer.execute(id, false, "La cuenta de destino no existe");
        settle.execute(TIMEOUT);

        assertThat(stateOf(id)).isEqualTo("CANCELLED");
        assertThat(stateOf(other)).isEqualTo("FUNDS_HELD");
        assertThat(balanceAndHeld()).containsExactly("1000.00", "200.00");
        assertThat(events(id)).containsExactly("FundsHeld", "InterbankTransferCancelled");
    }

    // Nunca se liberan fondos sin una respuesta del otro banco.
    @Test
    void anUnansweredTransferGoesToReviewAndKeepsTheFunds() throws Exception {
        UUID id = request("500.00", newKey());

        settle.execute(Duration.ZERO.minusSeconds(1));   // el plazo ya venció

        assertThat(stateOf(id)).isEqualTo("UNDER_REVIEW");
        assertThat(balanceAndHeld()).containsExactly("1000.00", "500.00");
        assertThat(events(id)).containsExactly("FundsHeld", "InterbankTransferUnderReview");
    }

    // Si el último paso falla, su transacción se deshace, se cuenta el intento y los fondos siguen retenidos.
    @Test
    void aFailingLastStepIsRetriedAndThenReviewed() throws Exception {
        UUID id = request("500.00", newKey());
        recordAnswer.execute(id, true, null);
        jdbc.sql("UPDATE accounts SET held = 0 WHERE id = :id").param("id", account).update();   // dato dañado

        for (int i = 0; i < 4; i++) {
            settle.execute(TIMEOUT);
        }
        assertThat(stateOf(id)).isEqualTo("SENT");
        settle.execute(TIMEOUT);

        assertThat(stateOf(id)).isEqualTo("UNDER_REVIEW");
        assertThat(balanceAndHeld()).containsExactly("1000.00", "0.00");
    }

    @Test
    void theSameKeyHoldsTheFundsOnce() throws Exception {
        String key = newKey();
        UUID first = request("500.00", key);

        assertThat(request("500.00", key)).isEqualTo(first);
        assertThat(balanceAndHeld()).containsExactly("1000.00", "500.00");
        post("300.00", key).andExpect(status().isConflict());
    }

    @Test
    void rejectsMoreThanTheAvailableBalance() throws Exception {
        request("800.00", newKey());

        post("200.01", newKey()).andExpect(status().isUnprocessableContent());
    }

    @Test
    void onlyTheOwnerOrATellerSeesTheTransfer() throws Exception {
        UUID id = request("10.00", newKey());

        mvc.perform(get("/api/v1/interbank-transfers/{id}", id).with(TestTokens.customer(customer)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FUNDS_HELD"));
        mvc.perform(get("/api/v1/interbank-transfers/{id}", id).with(TestTokens.teller()))
            .andExpect(status().isOk());
        mvc.perform(get("/api/v1/interbank-transfers/{id}", id).with(TestTokens.customer(customer + 1)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/customers/{id}/accounts", customer).with(TestTokens.customer(customer)))
            .andExpect(jsonPath("$[0].balance").value(1000.00))
            .andExpect(jsonPath("$[0].available").value(990.00));
    }

    private UUID request(String amount, String key) throws Exception {
        String body = post(amount, key).andExpect(status().isAccepted())
            .andReturn().getResponse().getContentAsString();
        return UUID.fromString(JsonPath.read(body, "$.id"));
    }

    private ResultActions post(String amount, String key) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/v1/interbank-transfers")
            .with(TestTokens.customer(customer)).header("Idempotency-Key", key)
            .contentType(MediaType.APPLICATION_JSON).content("""
                {"sourceAccountId": %d, "bankCode": "BANCOX", "targetAccount": "1234567890", "amount": %s}
                """.formatted(account, amount)));
    }

    private static String newKey() {
        return UUID.randomUUID().toString();
    }

    private String stateOf(UUID id) {
        return jdbc.sql("SELECT status FROM interbank_transfers WHERE id = :id").param("id", id)
            .query(String.class).single();
    }

    private List<String> balanceAndHeld() {
        return jdbc.sql("SELECT balance, held FROM accounts WHERE id = :id").param("id", account)
            .query((row, n) -> List.of(row.getBigDecimal("balance").toPlainString(),
                row.getBigDecimal("held").toPlainString())).single();
    }

    private List<String> events(UUID id) {
        return jdbc.sql("SELECT event_type FROM outbox_events WHERE envelope LIKE :id ORDER BY id")
            .param("id", "%" + id + "%").query(String.class).list();
    }
}
