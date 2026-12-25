package gt.edu.cunoc.banking.notifications.core.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gt.edu.cunoc.banking.TestTokens;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

// El proveedor de correo falla siempre: el registro se confirma igual y el aviso se reintenta hasta quedar FALLIDA.
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:notifications;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1",
    "banking.email.simulate-failure=true",
    "banking.notifications.retry.max-attempts=3",
    "banking.notifications.retry.initial-delay=100ms",
    "banking.notifications.retry.poll-interval=50ms"})
@AutoConfigureMockMvc
@WithMockUser(roles = "TELLER")   // estas pruebas actúan como cajero; las de dueño usan TestTokens
class NotificationFailureIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void emailFailureDoesNotRollBackRegistrationAndIsRetriedUntilItGivesUp() throws Exception {
        mvc.perform(post("/api/v1/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Sara Falla", "email": "sara.falla@example.test"}
                    """))
            .andExpect(status().isCreated());

        assertThat(jdbc.sql("SELECT COUNT(*) FROM customers WHERE email = :email")
            .param("email", "sara.falla@example.test").query(Long.class).single()).isEqualTo(1);
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
            mvc.perform(get("/api/v1/notifications").param("recipient", "sara.falla@example.test")
                    .with(TestTokens.teller()))   // await usa otro hilo: sin @WithMockUser
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].status").value("FALLIDA"))
                .andExpect(jsonPath("$.content[0].attempts").value(3)));
        mvc.perform(get("/api/v1/notifications").param("status", "ENVIADA"))
            .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void onlyTellersSeeTheLog() throws Exception {
        mvc.perform(get("/api/v1/notifications").with(TestTokens.customer(1))).andExpect(status().isForbidden());
    }
}
