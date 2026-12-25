package gt.edu.cunoc.banking.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gt.edu.cunoc.banking.RabbitTestConfiguration;
import gt.edu.cunoc.banking.TestTokens;
import gt.edu.cunoc.banking.shared.messaging.EventEnvelope;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

// El reporte diario y la bitácora se llenan solo con eventos: ningún caso de uso los llama.
// Llegan por RabbitMQ desde otros servicios: aquí los publica la propia prueba y hay que esperar a que se procesen.
@Import(RabbitTestConfiguration.class)
@SpringBootTest(properties = {"banking.messaging.enabled=true",
    "spring.datasource.url=jdbc:h2:mem:reports;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
class ReportsAndAuditIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private JsonMapper json;

    @Test
    void depositsUpdateTheReportAndTheAuditLog() throws Exception {
        publish("money.deposited", "MoneyDeposited", """
            {"movementId": 1, "accountId": 9, "holderId": 7, "amount": 100.00, "currency": "USD",
             "occurredAt": "2026-12-25T18:00:00Z"}""");
        publish("money.deposited", "MoneyDeposited", """
            {"movementId": 2, "accountId": 9, "holderId": 7, "amount": 50.25, "currency": "USD",
             "occurredAt": "2026-12-25T18:05:00Z"}""");

        await().untilAsserted(() -> mvc.perform(get("/api/v1/reports/daily-activity").param("date", "2026-12-25")
                .with(TestTokens.teller()))
            .andExpect(jsonPath("$.lastUpdatedAt").isNotEmpty())
            .andExpect(jsonPath("$.lines[0].operation").value("DEPOSIT"))
            .andExpect(jsonPath("$.lines[0].currency").value("USD"))
            .andExpect(jsonPath("$.lines[0].count").value(2))
            .andExpect(jsonPath("$.lines[0].amount").value(150.25)));
        await().untilAsserted(() -> audit("MoneyDeposited")
            .andExpect(jsonPath("$.page.totalElements").value(2))
            .andExpect(jsonPath("$.content[0].actor").value("cajero.reporte"))
            .andExpect(jsonPath("$.content[0].traceId").value("traza-de-prueba")));
    }

    // RabbitMQ puede entregar dos veces el mismo mensaje: el reporte no debe contar dos veces el mismo depósito.
    @Test
    void aDuplicatedEventCountsOnce() throws Exception {
        EventEnvelope deposit = new EventEnvelope(UUID.randomUUID(), "MoneyDeposited", 1, Instant.now(),
            "traza-de-prueba", "cajero.duplicado", json.readTree("""
                {"movementId": 3, "accountId": 9, "holderId": 7, "amount": 10.00, "currency": "GTQ",
                 "occurredAt": "2026-12-24T18:00:00Z"}"""));
        rabbit.convertAndSend("banking.events", "money.deposited", deposit);
        rabbit.convertAndSend("banking.events", "money.deposited", deposit);
        publish("money.withdrawn", "MoneyWithdrawn", """
            {"movementId": 4, "accountId": 9, "holderId": 7, "amount": 1.00, "currency": "GTQ",
             "occurredAt": "2026-12-24T18:01:00Z"}""");   // llega después: cuando se ve, los otros ya pasaron

        await().untilAsserted(() -> mvc.perform(get("/api/v1/reports/daily-activity").param("date", "2026-12-24")
                .with(TestTokens.teller()))
            .andExpect(jsonPath("$.lines.length()").value(2))
            .andExpect(jsonPath("$.lines[0].count").value(1))
            .andExpect(jsonPath("$.lines[0].amount").value(10.00)));
    }

    @Test
    void theAuditLogDoesNotKeepTheEmail() throws Exception {
        publish("customer.updated", "CustomerUpdated", """
            {"customerId": 7, "name": "Saul Cambio", "email": "saul.nuevo@example.test"}""");

        await().untilAsserted(() -> audit("CustomerUpdated")
            .andExpect(jsonPath("$.content[0].event.customerId").value(7)));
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

    private void publish(String routingKey, String type, String payload) {
        rabbit.convertAndSend("banking.events", routingKey, new EventEnvelope(UUID.randomUUID(), type, 1,
            Instant.now(), "traza-de-prueba", "cajero.reporte", json.readTree(payload)));
    }
}
