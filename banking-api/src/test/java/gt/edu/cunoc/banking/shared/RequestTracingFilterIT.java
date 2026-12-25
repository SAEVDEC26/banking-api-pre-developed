package gt.edu.cunoc.banking.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "TELLER")   // estas pruebas actúan como cajero
@ExtendWith(OutputCaptureExtension.class)
class RequestTracingFilterIT {

    @Autowired
    private MockMvc mvc;

    @Test
    void logsMethodPathStatusAndTraceIdOfEachRequest(CapturedOutput output) throws Exception {
        String traceId = mvc.perform(get("/api/v1/customers/999/profile-with-accounts"))
            .andExpect(status().isNotFound())
            .andReturn().getResponse().getHeader("X-Trace-Id");

        assertThat(output).containsPattern(
            "\\[" + traceId + "\\].*GET /api/v1/customers/999/profile-with-accounts -> 404 \\(\\d+ ms\\)");
    }

    @Test
    void generatesTraceIdAndAddsItToProblemDetails() throws Exception {
        MvcResult result = mvc.perform(get("/api/v1/customers/999/profile-with-accounts"))
            .andExpect(status().isNotFound())
            .andExpect(header().string("X-Trace-Id", org.hamcrest.Matchers.matchesPattern("[0-9a-f]{32}")))
            .andReturn();

        String traceId = result.getResponse().getHeader("X-Trace-Id");
        mvc.perform(get("/api/v1/customers/999/profile-with-accounts").header("X-Trace-Id", traceId))
            .andExpect(jsonPath("$.traceId").value(traceId));
    }

    @Test
    void keepsAValidIncomingTraceId() throws Exception {
        mvc.perform(get("/api/v1/status").header("X-Trace-Id", "caja-07-abc123"))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Trace-Id", "caja-07-abc123"));
    }

    @Test
    void replacesAnUnsafeIncomingTraceId() throws Exception {
        mvc.perform(get("/api/v1/status").header("X-Trace-Id", "id falso\\nERROR inyectado"))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Trace-Id", org.hamcrest.Matchers.matchesPattern("[0-9a-f]{32}")));
    }
}
