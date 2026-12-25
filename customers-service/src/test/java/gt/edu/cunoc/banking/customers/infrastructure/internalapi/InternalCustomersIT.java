package gt.edu.cunoc.banking.customers.infrastructure.internalapi;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;

// Tokens firmados de verdad: se comprueba quién puede usar /internal/** y quién no.
@SpringBootTest
@AutoConfigureMockMvc
class InternalCustomersIT {

    private static final String SERVICE_SECRET = "clave-de-pruebas-entre-servicios-de-32-bytes";
    private static final String USER_SECRET = "clave-de-pruebas-banking-api-de-32-bytes-o-mas";

    @Autowired
    private MockMvc mvc;

    @Test
    void aServiceRegistersAndReadsACustomer() throws Exception {
        String service = token(SERVICE_SECRET, "banking-internal", "customers-service", "SERVICE", 60);
        String created = mvc.perform(post("/internal/v1/customers").header("Authorization", service)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"Iris Interna\", \"email\": \"iris.interna@example.test\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(created, "$.id");

        mvc.perform(get("/internal/v1/customers/{id}", id).header("Authorization", service))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("iris.interna@example.test"));
        mvc.perform(get("/internal/v1/customers/999999").header("Authorization", service))
            .andExpect(status().isNotFound());
        mvc.perform(post("/internal/v1/customers").header("Authorization", service)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"Iris Repetida\", \"email\": \"iris.interna@example.test\"}"))
            .andExpect(status().isConflict());
    }

    @Test
    void rejectsEveryoneElse() throws Exception {
        for (String invalid : List.of(
                token(USER_SECRET, "banking-api", "customers-service", "TELLER", 60),           // un cajero
                token(USER_SECRET, "banking-internal", "customers-service", "SERVICE", 60),     // otra firma
                token(SERVICE_SECRET, "banking-internal", "accounts-service", "SERVICE", 60),   // otro destino
                token(SERVICE_SECRET, "banking-internal", "customers-service", "SERVICE", -600))) {  // vencido
            mvc.perform(get("/internal/v1/customers/1").header("Authorization", invalid))
                .andExpect(status().isUnauthorized());
        }
        mvc.perform(get("/internal/v1/customers/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void aServiceTokenDoesNotOpenTheUserApi() throws Exception {
        mvc.perform(get("/api/v1/customers").header("Authorization",
                token(SERVICE_SECRET, "banking-internal", "customers-service", "TELLER", 60)))
            .andExpect(status().isUnauthorized());
    }

    private static String token(String secret, String issuer, String audience, String role, long seconds) {
        Instant expiresAt = Instant.now().plusSeconds(seconds);
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject("prueba").audience(List.of(audience))
            .issuedAt(expiresAt.minusSeconds(3600)).expiresAt(expiresAt).claim("roles", List.of(role)).build();
        return "Bearer " + new NimbusJwtEncoder(new ImmutableSecret<>(secret.getBytes(StandardCharsets.UTF_8)))
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
