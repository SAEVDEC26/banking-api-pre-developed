package gt.edu.cunoc.banking.shared.security;

import static gt.edu.cunoc.banking.TestTokens.customer;
import static gt.edu.cunoc.banking.TestTokens.teller;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

// Inicio de sesión real (JWT firmado) y reglas de acceso: 200, 401 y 403 en Problem Details.
@SpringBootTest
@AutoConfigureMockMvc
class SecurityIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void loginIssuesTokenThatOpensProtectedEndpoint() throws Exception {
        createUser("cajero.login", "Clave#Prueba1", "TELLER", null);

        String body = mvc.perform(login("cajero.login", "Clave#Prueba1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tokenType").value("Bearer"))
            .andExpect(jsonPath("$.expiresIn").isNumber())
            .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.accessToken");

        mvc.perform(get("/api/v1/customers").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().isOk());
    }

    @Test
    void rejectsWrongPasswordWithProblemDetails() throws Exception {
        createUser("cajero.clave", "Clave#Prueba1", "TELLER", null);

        mvc.perform(login("cajero.clave", "otra-clave"))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.type").value("https://banking.example/problems/unauthorized"))
            .andExpect(jsonPath("$.detail").value("Usuario o contraseña incorrectos"));
    }

    @Test
    void rejectsUnknownUserWithTheSameMessage() throws Exception {
        mvc.perform(login("no.existe", "Clave#Prueba1"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.detail").value("Usuario o contraseña incorrectos"));
    }

    @Test
    void requestWithoutTokenIs401ProblemDetails() throws Exception {
        mvc.perform(get("/api/v1/customers"))
            .andExpect(status().isUnauthorized())
            .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.instance").value("/api/v1/customers"))
            .andExpect(jsonPath("$.traceId").exists());
    }

    @Test
    void tamperedTokenIs401() throws Exception {
        mvc.perform(get("/api/v1/customers").header(HttpHeaders.AUTHORIZATION, "Bearer abc.def.ghi"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.type").value("https://banking.example/problems/unauthorized"));
    }

    @Test
    void customerSeesOwnDataButNotAnotherCustomers() throws Exception {
        long own = createCustomer("duena.datos@example.com");
        long other = createCustomer("ajeno.datos@example.com");

        mvc.perform(get("/api/v1/customers/{id}", own).with(customer(own)))
            .andExpect(status().isOk());
        mvc.perform(get("/api/v1/customers/{id}", other).with(customer(own)))
            .andExpect(status().isForbidden())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.type").value("https://banking.example/problems/forbidden"))
            .andExpect(jsonPath("$.instance").value("/api/v1/customers/" + other));
    }

    @Test
    void customerCannotRegisterCustomers() throws Exception {
        mvc.perform(post("/api/v1/customers").with(customer(1L))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Sin Permiso", "email": "sin.permiso@example.com"}
                    """))
            .andExpect(status().isForbidden());
    }

    @Test
    void customerCannotTransferFromAnotherCustomersAccount() throws Exception {
        long owner = createCustomer("duena.cuenta@example.com");
        long intruder = createCustomer("intruso.cuenta@example.com");
        long account = openAccount(owner);

        mvc.perform(post("/api/v1/transfers").with(customer(intruder))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"sourceAccountId": %d, "targetAccountId": %d, "amount": 1.00}
                    """.formatted(account, openAccount(intruder))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.type").value("https://banking.example/problems/forbidden"));
    }

    private org.springframework.test.web.servlet.RequestBuilder login(String username, String password) {
        return post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"username": "%s", "password": "%s"}
                """.formatted(username, password));
    }

    private void createUser(String username, String password, String role, Long customerId) {
        jdbc.sql("INSERT INTO app_users (username, password_hash, role, customer_id) VALUES (?, ?, ?, ?)")
            .params(username, new BCryptPasswordEncoder().encode(password), role, customerId)
            .update();
    }

    private long createCustomer(String email) throws Exception {
        String body = mvc.perform(post("/api/v1/customers").with(teller())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Cliente Seguridad", "email": "%s"}
                    """.formatted(email)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private long openAccount(long customerId) throws Exception {
        String body = mvc.perform(post("/api/v1/accounts").with(teller())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerId": %d, "type": "SAVINGS"}
                    """.formatted(customerId)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }
}
