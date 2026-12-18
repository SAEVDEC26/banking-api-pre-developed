package gt.edu.cunoc.banking.shared;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "TELLER")
class ApiVersioningIT {

    @Autowired
    private MockMvc mvc;

    @Test
    void versionOneIsServed() throws Exception {
        mvc.perform(get("/api/v1/customers"))
            .andExpect(status().isOk());
    }

    @Test
    void unversionedBusinessPathNoLongerExists() throws Exception {
        mvc.perform(get("/api/customers"))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void unsupportedVersionIsABadRequest() throws Exception {
        mvc.perform(get("/api/v2/customers"))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void operationalEndpointsStayUnversioned() throws Exception {
        mvc.perform(get("/actuator/health"))
            .andExpect(status().isOk());
    }
}
