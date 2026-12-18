package gt.edu.cunoc.banking.notifications.core.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

// El proveedor de correo falla: el registro se confirma igual y el aviso queda FALLIDA.
@SpringBootTest(properties = "banking.email.simulate-failure=true")
@AutoConfigureMockMvc
@WithMockUser(roles = "TELLER")   // estas pruebas actúan como cajero; las de dueño usan TestTokens
class NotificationFailureIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void emailFailureDoesNotRollBackRegistrationAndIsRecorded() throws Exception {
        mvc.perform(post("/api/v1/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Sara Falla", "email": "sara.falla@example.test"}
                    """))
            .andExpect(status().isCreated());

        assertThat(jdbc.sql("SELECT COUNT(*) FROM customers WHERE email = :email")
            .param("email", "sara.falla@example.test").query(Long.class).single()).isEqualTo(1);
        assertThat(jdbc.sql("SELECT status, attempts FROM notifications WHERE recipient = :to")
            .param("to", "sara.falla@example.test")
            .query((rs, n) -> rs.getString("status") + "/" + rs.getInt("attempts")).list())
            .containsExactly("FALLIDA/1");
    }
}
