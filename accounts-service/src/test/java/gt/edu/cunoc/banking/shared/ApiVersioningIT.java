package gt.edu.cunoc.banking.shared;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gt.edu.cunoc.banking.TestTokens;
import java.net.URI;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ApiVersioningIT {

    @Autowired
    private MockMvc mvc;

    // Las reglas de seguridad comparan "/api/v1/...": con otra forma de escribir la versión 1, un cliente podría
    // depositarse dinero.
    @ParameterizedTest
    @ValueSource(strings = {"v1.0", "v01", "vx", "%76%31.0"})
    void onlyOneSpellingOfTheVersionIsAccepted(String version) throws Exception {
        mvc.perform(post(URI.create("/api/" + version + "/accounts/1/deposits")).with(TestTokens.customer(1L))
                .header("Idempotency-Key", "version-0001")
                .contentType(MediaType.APPLICATION_JSON).content("{\"amount\": 10.00}"))
            .andExpect(status().isBadRequest());
    }
}
