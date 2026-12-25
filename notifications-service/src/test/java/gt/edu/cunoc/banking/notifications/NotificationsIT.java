package gt.edu.cunoc.banking.notifications;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gt.edu.cunoc.banking.TestTokens;
import gt.edu.cunoc.banking.notifications.core.event.ContactNotFoundException;
import gt.edu.cunoc.banking.notifications.core.event.CustomerSnapshot;
import gt.edu.cunoc.banking.notifications.core.event.NotificationEvents;
import gt.edu.cunoc.banking.notifications.core.event.TransferCompleted;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

// Lo que hace el servicio con cada evento, sin RabbitMQ: el proveedor de correo es el simulado.
@SpringBootTest
@AutoConfigureMockMvc
class NotificationsIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private NotificationEvents events;

    @Test
    void aRegisteredCustomerGetsTheWelcomeEmail() throws Exception {
        events.customerRegistered(customer(101, "ana.aviso@example.test", 0));

        await().untilAsserted(() -> search("ana.aviso@example.test")
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].kind").value("BIENVENIDA"))
            .andExpect(jsonPath("$.content[0].status").value("ENVIADA"))
            .andExpect(jsonPath("$.content[0].attempts").value(1)));
    }

    @Test
    void aTransferIsNotifiedToTheLatestKnownEmail() throws Exception {
        events.customerRegistered(customer(102, "eva.vieja@example.test", 0));
        events.customerUpdated(customer(102, "eva.nueva@example.test", 20));
        events.customerUpdated(customer(102, "eva.atrasada@example.test", 10));   // llegó tarde: no reemplaza

        events.transferCompleted(new TransferCompleted(1L, 2L, 102L, new BigDecimal("75.00"), "GTQ"));

        search("eva.nueva@example.test")
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].kind").value("TRANSFERENCIA"));
        search("eva.atrasada@example.test").andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void aTransferOfAnUnknownCustomerIsRejected() {
        assertThatThrownBy(() -> events.transferCompleted(
            new TransferCompleted(1L, 2L, 999L, new BigDecimal("5.00"), "GTQ")))
            .isInstanceOf(ContactNotFoundException.class);
    }

    @Test
    void onlyTellersSeeTheLog() throws Exception {
        mvc.perform(get("/api/v1/notifications").with(TestTokens.customer(1))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/notifications")).andExpect(status().isUnauthorized());
    }

    private ResultActions search(String recipient) throws Exception {
        return mvc.perform(get("/api/v1/notifications").param("recipient", recipient).with(TestTokens.teller()));
    }

    private static CustomerSnapshot customer(long id, String email, int second) {
        return new CustomerSnapshot(id, "Cliente de Prueba", email,
            Instant.parse("2026-12-25T10:00:00Z").plusSeconds(second));
    }
}
