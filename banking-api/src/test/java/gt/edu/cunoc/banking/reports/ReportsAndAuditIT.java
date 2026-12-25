package gt.edu.cunoc.banking.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import gt.edu.cunoc.banking.FakeCustomers;
import gt.edu.cunoc.banking.RabbitTestConfiguration;
import gt.edu.cunoc.banking.TestTokens;
import gt.edu.cunoc.banking.shared.messaging.EventEnvelope;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

// El reporte diario y la bitácora se llenan solo con eventos: ningún caso de uso los llama.
// La bitácora los recibe por RabbitMQ, así que hay que esperar a que lleguen.
@Import(RabbitTestConfiguration.class)
@SpringBootTest(properties = {"banking.messaging.enabled=true",
    "spring.datasource.url=jdbc:h2:mem:reports;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
@WithMockUser(username = "cajero.reporte", roles = "TELLER")
class ReportsAndAuditIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private FakeCustomers customers;

    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private JsonMapper json;

    @Test
    void aDepositUpdatesTheReportAndTheAuditLog() throws Exception {
        Long customer = customers.register("Rita Reporte", "rita.reporte@example.test").id();
        Integer account = idOf(postJson("/api/v1/accounts",
            "{\"customerId\": %d, \"type\": \"SAVINGS\", \"currency\": \"USD\"}".formatted(customer)));

        for (String amount : List.of("100.00", "50.25")) {
            mvc.perform(postJson("/api/v1/accounts/" + account + "/deposits", "{\"amount\": " + amount + "}")
                    .header("Idempotency-Key", "dep-reporte-" + amount.replace('.', '-')))
                .andExpect(status().isCreated());
        }

        mvc.perform(get("/api/v1/reports/daily-activity"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.lastUpdatedAt").isNotEmpty())
            .andExpect(jsonPath("$.lines[0].operation").value("DEPOSIT"))
            .andExpect(jsonPath("$.lines[0].currency").value("USD"))
            .andExpect(jsonPath("$.lines[0].count").value(2))
            .andExpect(jsonPath("$.lines[0].amount").value(150.25));

        await().untilAsserted(() -> audit("MoneyDeposited")
            .andExpect(jsonPath("$.page.totalElements").value(2))
            .andExpect(jsonPath("$.content[0].actor").value("cajero.reporte"))
            .andExpect(jsonPath("$.content[0].traceId").isNotEmpty())
            .andExpect(jsonPath("$.content[0].event.amount").value(50.25)));
        audit(null)
            .andExpect(jsonPath("$.content[*].eventType", hasItem("AccountOpened")));
    }

    // CustomerUpdated lo publica customers-service: aquí llega ya como mensaje.
    @Test
    void anEventFromAnotherServiceIsRecordedWithoutTheEmail() throws Exception {
        rabbit.convertAndSend("banking.events", "customer.updated", new EventEnvelope(UUID.randomUUID(),
            "CustomerUpdated", 1, Instant.now(), "traza-de-prueba", "cajero", json.readTree("""
                {"customerId": 7, "name": "Saul Cambio", "email": "saul.nuevo@example.test"}""")));

        await().untilAsserted(() -> audit("CustomerUpdated")
            .andExpect(jsonPath("$.content[0].event.customerId").value(7))
            .andExpect(jsonPath("$.content[0].traceId").value("traza-de-prueba")));
        String entries = audit("CustomerUpdated").andReturn().getResponse().getContentAsString();
        assertThat(entries).doesNotContain("saul.nuevo");
    }

    @Test
    void onlyTellersSeeReportsAndAudit() throws Exception {
        mvc.perform(get("/api/v1/reports/daily-activity").with(TestTokens.customer(1)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/audit-events").with(TestTokens.customer(1))).andExpect(status().isForbidden());
    }

    // El token va en cada petición: await consulta desde otro hilo, sin el usuario de @WithMockUser.
    private ResultActions audit(String type) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/v1/audit-events").with(TestTokens.teller());
        return mvc.perform(type == null ? request : request.param("type", type));
    }

    private Integer idOf(MockHttpServletRequestBuilder request) throws Exception {
        return JsonPath.read(mvc.perform(request).andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static MockHttpServletRequestBuilder postJson(String path, String body) {
        return post(path).contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
