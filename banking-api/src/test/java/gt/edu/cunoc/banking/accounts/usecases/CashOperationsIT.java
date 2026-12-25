package gt.edu.cunoc.banking.accounts.usecases;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import gt.edu.cunoc.banking.TestTokens;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

// Depósitos y retiros en ventanilla: saldo, movimientos, clave de idempotencia y permisos.
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "TELLER")
class CashOperationsIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void depositsAndWithdrawsKeepingTheBalanceInEachMovement() throws Exception {
        long account = openAccount();

        mvc.perform(operation("deposits", account, "500.00", "dep-basico-1"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.balance").value(500.00))
            .andExpect(jsonPath("$.currency").value("GTQ"));
        mvc.perform(operation("withdrawals", account, "120.50", "ret-basico-1"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.balance").value(379.50));

        assertThat(balanceOf(account)).isEqualByComparingTo("379.50");
        assertThat(jdbc.sql("""
                SELECT operation || ' ' || movement_type || ' ' || balance_after FROM movements
                WHERE account_id = :id ORDER BY id
                """).param("id", account).query(String.class).list())
            .containsExactly("DEPOSIT CREDIT 500.00", "WITHDRAWAL DEBIT 379.50");
    }

    @Test
    void repeatingTheRequestWithTheSameKeyDoesNotApplyItAgain() throws Exception {
        long account = openAccount();
        String first = mvc.perform(operation("deposits", account, "100.00", "dep-repetido-1"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

        String second = mvc.perform(operation("deposits", account, "100.00", "dep-repetido-1"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertThat((Integer) JsonPath.read(second, "$.movementId"))
            .isEqualTo((Integer) JsonPath.read(first, "$.movementId"));
        assertThat(balanceOf(account)).isEqualByComparingTo("100.00");
    }

    @Test
    void rejectsAKeyThatBelongsToAnotherOperation() throws Exception {
        long account = openAccount();
        mvc.perform(operation("deposits", account, "100.00", "clave-reusada-1")).andExpect(status().isCreated());

        mvc.perform(operation("withdrawals", account, "100.00", "clave-reusada-1"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("La clave de idempotencia ya se usó en otra operación"));
        assertThat(balanceOf(account)).isEqualByComparingTo("100.00");
    }

    @Test
    void theDailyLimitAddsUpTheWithdrawalsOfTheDay() throws Exception {
        long account = openAccount();
        mvc.perform(operation("deposits", account, "9000.00", "dep-limite-1")).andExpect(status().isCreated());
        mvc.perform(operation("withdrawals", account, "3000.00", "ret-limite-1")).andExpect(status().isCreated());

        mvc.perform(operation("withdrawals", account, "2000.01", "ret-limite-2"))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("El retiro supera el límite diario de 5000.00 GTQ"));
        mvc.perform(operation("withdrawals", account, "2000.00", "ret-limite-3")).andExpect(status().isCreated());
        assertThat(balanceOf(account)).isEqualByComparingTo("4000.00");
    }

    @Test
    void rejectsAWithdrawalWithoutFunds() throws Exception {
        long account = openAccount();

        mvc.perform(operation("withdrawals", account, "0.01", "ret-sin-fondos-1"))
            .andExpect(status().isUnprocessableContent());
        assertThat(balanceOf(account)).isEqualByComparingTo("0.00");
    }

    @Test
    void requiresTheIdempotencyKeyAndAValidAmount() throws Exception {
        mvc.perform(post("/api/v1/accounts/1/deposits").contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\": 10}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("Falta la cabecera Idempotency-Key"));
        mvc.perform(operation("deposits", 1, "-1", "dep-invalido-1"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("amount"));
    }

    @Test
    void onlyTellersOperateInCash() throws Exception {
        long account = openAccount();
        mvc.perform(operation("deposits", account, "10.00", "dep-cliente-1").with(TestTokens.customer(1)))
            .andExpect(status().isForbidden());
    }

    @Test
    void theStatementShowsTheOperation() throws Exception {
        long account = openAccount();
        mvc.perform(operation("deposits", account, "80.00", "dep-estado-1")).andExpect(status().isCreated());
        String today = LocalDate.now(ZoneId.of("America/Guatemala")).toString();

        mvc.perform(get("/api/v1/accounts/{id}/statement", account).param("from", today).param("to", today))
            .andExpect(jsonPath("$.lines[0].operation").value("DEPOSIT"))
            .andExpect(jsonPath("$.lines[0].balanceAfter").value(80.00));
        mvc.perform(get("/api/v1/accounts/{id}/statement", account).param("from", today).param("to", today)
                .accept(MediaType.APPLICATION_PDF))
            .andExpect(status().isOk());
    }

    private MockHttpServletRequestBuilder operation(String kind, long account, String amount, String key) {
        return post("/api/v1/accounts/{id}/" + kind, account)
            .header("Idempotency-Key", key)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"amount\": %s}".formatted(amount));
    }

    private long openAccount() {
        return jdbc.sql("""
                INSERT INTO accounts (customer_id, account_type, balance, currency)
                VALUES (900, 'SAVINGS', 0, 'GTQ')
                """).update() == 1
            ? jdbc.sql("SELECT MAX(id) FROM accounts").query(Long.class).single() : -1;
    }

    private BigDecimal balanceOf(long account) {
        return jdbc.sql("SELECT balance FROM accounts WHERE id = :id").param("id", account)
            .query(BigDecimal.class).single();
    }
}
