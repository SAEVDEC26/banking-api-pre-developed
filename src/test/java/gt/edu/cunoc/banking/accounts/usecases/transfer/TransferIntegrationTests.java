package gt.edu.cunoc.banking.accounts.usecases.transfer;

import static gt.edu.cunoc.banking.TestTokens.customer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import gt.edu.cunoc.banking.TestcontainersConfiguration;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)   // PostgreSQL real: transacciones y restricciones como en producción
@AutoConfigureMockMvc
@WithMockUser(roles = "TELLER")   // estas pruebas actúan como cajero; las de dueño usan TestTokens
class TransferIntegrationTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void transfersBetweenAccountsAndRecordsTwoMovements() throws Exception {
        long source = openAccountWithBalance("transfer.ok@example.com", "500.00");
        long target = openAccountWithBalance("transfer.ok.target@example.com", "0.00");

        String body = mvc.perform(transfer(source, target, "120.50"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.sourceBalance").value(379.50))
            .andExpect(jsonPath("$.targetBalance").value(120.50))
            .andExpect(jsonPath("$.amount").value(120.50))
            .andReturn().getResponse().getContentAsString();

        UUID transferId = UUID.fromString(JsonPath.read(body, "$.transferId"));
        assertThat(balanceOf(source)).isEqualByComparingTo("379.50");
        assertThat(balanceOf(target)).isEqualByComparingTo("120.50");
        assertThat(movementsOf(transferId)).isEqualTo(2);
    }

    @Test
    void rejectsTransferWithoutFundsAndChangesNothing() throws Exception {
        long source = openAccountWithBalance("transfer.poor@example.com", "100.00");
        long target = openAccountWithBalance("transfer.poor.target@example.com", "0.00");

        mvc.perform(transfer(source, target, "100.01"))
            .andExpect(status().isUnprocessableContent())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.type").value("https://banking.example/problems/business-rule"))
            .andExpect(jsonPath("$.detail").value("Fondos insuficientes en la cuenta de origen"))
            .andExpect(jsonPath("$.instance").value("/api/transfers"));

        assertThat(balanceOf(source)).isEqualByComparingTo("100.00");
        assertThat(balanceOf(target)).isEqualByComparingTo("0.00");
        assertThat(jdbc.sql("SELECT COUNT(*) FROM movements WHERE account_id IN (:ids)")
            .param("ids", java.util.List.of(source, target)).query(Long.class).single()).isZero();
    }

    @Test
    void rejectsUnknownAccount() throws Exception {
        long source = openAccountWithBalance("transfer.unknown@example.com", "50.00");

        mvc.perform(transfer(source, 999_999L, "10.00"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Cuenta no encontrada"));
        assertThat(balanceOf(source)).isEqualByComparingTo("50.00");
    }

    @Test
    void rejectsSameAccountAndInvalidAmount() throws Exception {
        mvc.perform(transfer(1L, 1L, "10.001"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[*].field").value(
                org.hamcrest.Matchers.containsInAnyOrder("differentAccounts", "amount")));
    }

    private org.springframework.test.web.servlet.RequestBuilder transfer(long source, long target, String amount) {
        return post("/api/transfers")
            .with(customer(ownerOf(source)))
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"sourceAccountId": %d, "targetAccountId": %d, "amount": %s}
                """.formatted(source, target, amount));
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
            .param("balance", new java.math.BigDecimal(balance))
            .param("id", accountId)
            .update();
        return accountId;
    }

    private java.math.BigDecimal balanceOf(long accountId) {
        return jdbc.sql("SELECT balance FROM accounts WHERE id = :id")
            .param("id", accountId).query(java.math.BigDecimal.class).single();
    }

    private long movementsOf(UUID transferId) {
        return jdbc.sql("SELECT COUNT(*) FROM movements WHERE transfer_id = :id")
            .param("id", transferId).query(Long.class).single();
    }

    // Transferir es del CUSTOMER dueño de la cuenta de origen: el token simulado lleva su customer_id.
    private long ownerOf(long accountId) {
        return jdbc.sql("SELECT customer_id FROM accounts WHERE id = :id")
            .param("id", accountId).query(Long.class).optional().orElse(0L);
    }
}
