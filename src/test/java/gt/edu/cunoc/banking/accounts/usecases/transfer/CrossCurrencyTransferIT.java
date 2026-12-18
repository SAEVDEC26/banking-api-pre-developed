package gt.edu.cunoc.banking.accounts.usecases.transfer;

import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static gt.edu.cunoc.banking.TestTokens.customer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

// Transferencia entre monedas de punta a punta: HTTP → caso de uso → adaptador RestClient → WireMock.
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "TELLER")   // el cajero abre las cuentas; la transferencia usa el token del dueño
class CrossCurrencyTransferIT {

    @RegisterExtension
    static WireMockExtension frankfurter = WireMockExtension.newInstance()
        .options(wireMockConfig().dynamicPort())
        .build();

    // La URL del proveedor se conoce cuando WireMock arranca; se entrega a Spring antes de crear el contexto.
    @DynamicPropertySource
    static void exchangeRateUrl(DynamicPropertyRegistry registry) {
        registry.add("banking.exchange-rate.base-url", frankfurter::baseUrl);
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void creditsTheConvertedAmountAndRecordsTheRate() throws Exception {
        frankfurter.stubFor(WireMock.get("/v2/rate/GTQ/USD").willReturn(okJson("""
            {"date": "2026-12-18", "base": "GTQ", "quote": "USD", "rate": 0.1309}
            """)));
        long source = account("fx.ok@example.com", "GTQ", "1000.00");
        long target = account("fx.ok.target@example.com", "USD", "0.00");

        mvc.perform(transfer(source, target, "100.00"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.amount").value(100.00))
            .andExpect(jsonPath("$.currency").value("GTQ"))
            .andExpect(jsonPath("$.creditedAmount").value(13.09))
            .andExpect(jsonPath("$.creditedCurrency").value("USD"))
            .andExpect(jsonPath("$.exchangeRate").value(0.1309));

        assertThat(balanceOf(source)).isEqualByComparingTo("900.00");
        assertThat(balanceOf(target)).isEqualByComparingTo("13.09");
        assertThat(jdbc.sql("SELECT exchange_rate FROM movements WHERE account_id = :id")
            .param("id", target).query(BigDecimal.class).single()).isEqualByComparingTo("0.1309");
    }

    @Test
    void anUnavailableProviderIs503AndChangesNothing() throws Exception {
        frankfurter.stubFor(WireMock.get(urlPathMatching("/v2/rate/.*")).willReturn(serverError()));
        long source = account("fx.down@example.com", "GTQ", "1000.00");
        long target = account("fx.down.target@example.com", "USD", "0.00");

        mvc.perform(transfer(source, target, "100.00"))
            .andExpect(status().isServiceUnavailable())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.type").value("https://banking.example/problems/service-unavailable"))
            .andExpect(jsonPath("$.instance").value("/api/v1/transfers"));

        assertThat(balanceOf(source)).isEqualByComparingTo("1000.00");
        assertThat(balanceOf(target)).isEqualByComparingTo("0.00");
        assertThat(jdbc.sql("SELECT COUNT(*) FROM movements WHERE account_id IN (:ids)")
            .param("ids", List.of(source, target)).query(Long.class).single()).isZero();
    }

    @Test
    void sameCurrencyNeverCallsTheProvider() throws Exception {
        long source = account("fx.same@example.com", "USD", "50.00");
        long target = account("fx.same.target@example.com", "USD", "0.00");

        mvc.perform(transfer(source, target, "20.00"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.creditedAmount").value(20.00))
            .andExpect(jsonPath("$.exchangeRate").doesNotExist());

        frankfurter.verify(0, getRequestedFor(urlPathMatching(".*")));
    }

    private RequestBuilder transfer(long source, long target, String amount) {
        return post("/api/v1/transfers")
            .with(customer(ownerOf(source)))
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"sourceAccountId": %d, "targetAccountId": %d, "amount": %s}
                """.formatted(source, target, amount));
    }

    // Abre la cuenta por la API con su moneda; el saldo inicial se fija en la base (no hay depósitos).
    private long account(String email, String currency, String balance) throws Exception {
        String customer = mvc.perform(post("/api/v1/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Cliente Divisas", "email": "%s"}
                    """.formatted(email)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long customerId = ((Number) JsonPath.read(customer, "$.id")).longValue();
        String account = mvc.perform(post("/api/v1/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerId": %d, "type": "CHECKING", "currency": "%s"}
                    """.formatted(customerId, currency)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.currency").value(currency))
            .andReturn().getResponse().getContentAsString();
        long accountId = ((Number) JsonPath.read(account, "$.id")).longValue();
        jdbc.sql("UPDATE accounts SET balance = :balance WHERE id = :id")
            .param("balance", new BigDecimal(balance)).param("id", accountId).update();
        return accountId;
    }

    private BigDecimal balanceOf(long accountId) {
        return jdbc.sql("SELECT balance FROM accounts WHERE id = :id")
            .param("id", accountId).query(BigDecimal.class).single();
    }

    private long ownerOf(long accountId) {
        return jdbc.sql("SELECT customer_id FROM accounts WHERE id = :id")
            .param("id", accountId).query(Long.class).single();
    }
}
