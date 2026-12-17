package gt.edu.cunoc.banking.accounts.usecases.statement;

import static gt.edu.cunoc.banking.TestTokens.customer;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "TELLER")   // estas pruebas actúan como cajero; las de dueño usan TestTokens
class AccountStatementIntegrationTests {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Guatemala"));

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void listsMovementsOfTheAccountInTheRange() throws Exception {
        long source = openAccountWithBalance("statement.source@example.com", "300.00");
        long target = openAccountWithBalance("statement.target@example.com", "0.00");
        transfer(source, target, "100.00");
        transfer(source, target, "25.50");

        mvc.perform(statement(source, TODAY.minusDays(1), TODAY))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accountId").value(source))
            .andExpect(jsonPath("$.lines", hasSize(2)))
            .andExpect(jsonPath("$.lines[0].type").value("DEBIT"))
            .andExpect(jsonPath("$.lines[0].amount").value(100.00))
            .andExpect(jsonPath("$.lines[1].amount").value(25.50));

        mvc.perform(statement(target, TODAY, TODAY))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.lines", hasSize(2)))
            .andExpect(jsonPath("$.lines[0].type").value("CREDIT"));
    }

    @Test
    void returnsEmptyListOutsideTheRange() throws Exception {
        long source = openAccountWithBalance("statement.empty@example.com", "50.00");
        long target = openAccountWithBalance("statement.empty.target@example.com", "0.00");
        transfer(source, target, "10.00");

        mvc.perform(statement(source, TODAY.minusDays(30), TODAY.minusDays(1)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.lines", hasSize(0)));
    }

    @Test
    void rejectsInvertedRangeAndUnknownAccount() throws Exception {
        mvc.perform(statement(1L, TODAY, TODAY.minusDays(1)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("La fecha inicial no puede ser posterior a la fecha final"));

        mvc.perform(statement(999_999L, TODAY, TODAY))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Cuenta no encontrada"));
    }

    private org.springframework.test.web.servlet.RequestBuilder statement(long id, LocalDate from, LocalDate to) {
        return get("/api/accounts/{id}/statement", id)
            .param("from", from.toString())
            .param("to", to.toString());
    }

    private void transfer(long source, long target, String amount) throws Exception {
        mvc.perform(post("/api/transfers")
                .with(customer(ownerOf(source)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"sourceAccountId": %d, "targetAccountId": %d, "amount": %s}
                    """.formatted(source, target, amount)))
            .andExpect(status().isCreated());
    }

    // No hay operación de depósito: el saldo inicial de la prueba se fija directamente en la base.
    private long openAccountWithBalance(String email, String balance) throws Exception {
        String customer = mvc.perform(post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Cliente Prueba", "email": "%s"}
                    """.formatted(email)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        Number customerId = JsonPath.read(customer, "$.id");
        String account = mvc.perform(post("/api/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerId": %d, "type": "SAVINGS"}
                    """.formatted(customerId.longValue())))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long accountId = ((Number) JsonPath.read(account, "$.id")).longValue();
        jdbc.sql("UPDATE accounts SET balance = :balance WHERE id = :id")
            .param("balance", new BigDecimal(balance))
            .param("id", accountId)
            .update();
        return accountId;
    }

    // Transferir es del CUSTOMER dueño de la cuenta de origen: el token simulado lleva su customer_id.
    private long ownerOf(long accountId) {
        return jdbc.sql("SELECT customer_id FROM accounts WHERE id = :id")
            .param("id", accountId).query(Long.class).optional().orElse(0L);
    }
}
