package gt.edu.cunoc.banking.shared;

import static gt.edu.cunoc.banking.TestTokens.teller;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

// Health y probes sin token y sin detalles; nada más de Actuator expuesto por HTTP.
@SpringBootTest
@AutoConfigureMockMvc
class ActuatorIntegrationTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void healthAndProbesAnswerWithoutToken() throws Exception {
        mvc.perform(get("/actuator/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"))
            .andExpect(jsonPath("$.components").doesNotExist());
        mvc.perform(get("/actuator/health/liveness"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/actuator/health/readiness"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void envIsNotExposedEvenWithAToken() throws Exception {
        mvc.perform(get("/actuator/env").with(teller()))
            .andExpect(status().isNotFound());
    }
}
