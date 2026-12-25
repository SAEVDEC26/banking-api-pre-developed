package gt.edu.cunoc.banking.notifications;

import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import gt.edu.cunoc.banking.RabbitTestConfiguration;
import gt.edu.cunoc.banking.TestTokens;
import gt.edu.cunoc.banking.TestcontainersConfiguration;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

// De la cola al correo, con RabbitMQ y PostgreSQL reales. El mensaje se escribe a mano: es el contrato JSON que
// acuerdan los servicios, no una clase compartida.
@Import({RabbitTestConfiguration.class, TestcontainersConfiguration.class})
@SpringBootTest(properties = "banking.messaging.enabled=true")
@AutoConfigureMockMvc
class NotificationsQueueIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RabbitTemplate rabbit;

    @Test
    void aCustomerRegisteredMessageEndsAsASentEmail() {
        send("customer.registered", """
            {"eventId": "%s", "eventType": "CustomerRegistered", "version": 1,
             "occurredAt": "2026-12-25T10:00:00Z", "correlationId": "traza-de-prueba", "actor": "cajero",
             "payload": {"customerId": 7, "name": "Nora Cola", "email": "nora.cola@example.test",
                         "occurredAt": "2026-12-25T10:00:00Z", "campoNuevo": "se ignora"}}
            """.formatted(UUID.randomUUID()));

        await().untilAsserted(() -> mvc.perform(get("/api/v1/notifications")
                .param("recipient", "nora.cola@example.test").with(TestTokens.teller()))
            .andExpect(jsonPath("$.content[0].status").value("ENVIADA")));
    }

    private void send(String routingKey, String json) {
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        rabbit.send("banking.events", routingKey, new Message(json.getBytes(StandardCharsets.UTF_8), properties));
    }
}
