package gt.edu.cunoc.banking.shared;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

    // Las reglas de seguridad comparan "/api/v1/...": otra forma de escribir la versión 1 las evadiría.
    @ParameterizedTest
    @ValueSource(strings = {"/api/v1.0/customers", "/api/v01/customers", "/api/vx/customers", "/api/version/customers",
        "/api/%76%31.0/customers"})
    void onlyOneSpellingOfTheVersionIsAccepted(String path) throws Exception {
        mvc.perform(get(URI.create(path)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void operationalEndpointsStayUnversioned() throws Exception {
        mvc.perform(get("/actuator/health"))
            .andExpect(status().isOk());
    }
}
