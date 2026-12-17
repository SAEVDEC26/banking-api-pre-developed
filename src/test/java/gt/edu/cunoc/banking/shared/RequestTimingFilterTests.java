package gt.edu.cunoc.banking.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "TELLER")   // estas pruebas actúan como cajero; las de dueño usan TestTokens
@ExtendWith(OutputCaptureExtension.class)
class RequestTimingFilterTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void logsMethodPathAndStatusOfEachRequest(CapturedOutput output) throws Exception {
        mvc.perform(get("/api/status")).andExpect(status().isOk());
        mvc.perform(get("/api/customers/999")).andExpect(status().isNotFound());

        assertThat(output)
            .containsPattern("\\[HTTP\\] GET /api/status -> 200 \\(\\d+ ms\\)")
            .containsPattern("\\[HTTP\\] GET /api/customers/999 -> 404 \\(\\d+ ms\\)");
    }
}
