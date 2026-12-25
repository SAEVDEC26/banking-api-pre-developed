package gt.edu.cunoc.banking.notifications;

import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import gt.edu.cunoc.banking.TestTokens;
import gt.edu.cunoc.banking.notifications.core.event.CustomerSnapshot;
import gt.edu.cunoc.banking.notifications.core.event.NotificationEvents;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

// El proveedor de correo falla siempre: el aviso se reintenta y al final queda FALLIDA.
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:failures;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1",
    "banking.email.simulate-failure=true",
    "banking.notifications.retry.max-attempts=3"})
@AutoConfigureMockMvc
class NotificationFailureIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private NotificationEvents events;

    @Test
    void anEmailFailureIsRetriedUntilItGivesUp() {
        events.customerRegistered(new CustomerSnapshot(1L, "Sara Falla", "sara.falla@example.test", Instant.now()));

        await().untilAsserted(() -> mvc.perform(get("/api/v1/notifications")
                .param("recipient", "sara.falla@example.test").with(TestTokens.teller()))
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].status").value("FALLIDA"))
            .andExpect(jsonPath("$.content[0].attempts").value(3)));
    }
}
