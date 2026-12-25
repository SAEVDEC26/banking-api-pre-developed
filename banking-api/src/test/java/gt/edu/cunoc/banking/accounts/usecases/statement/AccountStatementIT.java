package gt.edu.cunoc.banking.accounts.usecases.statement;

import static gt.edu.cunoc.banking.TestTokens.customer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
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
class AccountStatementIT {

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
    void exportsThePdfWhenTheClientAcceptsPdf() throws Exception {
        long source = openAccountWithBalance("statement.pdf@example.com", "300.00");
        long target = openAccountWithBalance("statement.pdf.target@example.com", "0.00");
        transfer(source, target, "100.00");

        byte[] pdf = mvc.perform(statement(source, TODAY, TODAY).accept(MediaType.APPLICATION_PDF))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF))
            .andExpect(header().string("Content-Disposition", startsWith("inline; filename=")))
            .andReturn().getResponse().getContentAsByteArray();

        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        String text = new PdfTextExtractor(new PdfReader(pdf)).getTextFromPage(1);
        assertThat(text).contains("Estado de cuenta", "Cuenta " + source, "100.00");
    }

    @Test
    void jsonIsStillTheDefaultAndOtherRepresentationsAreNotAcceptable() throws Exception {
        mvc.perform(statement(1L, TODAY, TODAY).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON));

        mvc.perform(statement(1L, TODAY, TODAY).accept(MediaType.IMAGE_PNG))
            .andExpect(status().isNotAcceptable());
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

    private MockHttpServletRequestBuilder statement(long id, LocalDate from, LocalDate to) {
        return get("/api/v1/accounts/{id}/statement", id)
            .param("from", from.toString())
            .param("to", to.toString());
    }

    private void transfer(long source, long target, String amount) throws Exception {
        mvc.perform(post("/api/v1/transfers")
                .with(customer(ownerOf(source)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"sourceAccountId": %d, "targetAccountId": %d, "amount": %s}
                    """.formatted(source, target, amount)))
            .andExpect(status().isCreated());
    }

    // No hay operación de depósito: el saldo inicial de la prueba se fija directamente en la base.
    private long openAccountWithBalance(String email, String balance) throws Exception {
        String customer = mvc.perform(post("/api/v1/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Cliente Prueba", "email": "%s"}
                    """.formatted(email)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        Number customerId = JsonPath.read(customer, "$.id");
        String account = mvc.perform(post("/api/v1/accounts")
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
