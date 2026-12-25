package gt.edu.cunoc.banking.identity.usecases.register;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import gt.edu.cunoc.banking.FakeCustomers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class RegisterUserIT {

    @Autowired
    private FakeCustomers customers;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void aNewUserCanLogInAndSeeOnlyTheirOwnProfile() throws Exception {
        String registered = mvc.perform(register("nora.nueva", "Clave#Segura1", "nora.nueva@example.test"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.username").value("nora.nueva"))
            .andReturn().getResponse().getContentAsString();
        Integer customerId = JsonPath.read(registered, "$.customerId");
        assertThat(jdbc.sql("SELECT role || ' ' || password_hash FROM app_users WHERE username = 'nora.nueva'")
            .query(String.class).single()).startsWith("CUSTOMER $2").doesNotContain("Clave#Segura1");

        String login = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"nora.nueva\", \"password\": \"Clave#Segura1\"}"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = "Bearer " + JsonPath.read(login, "$.accessToken");

        mvc.perform(get("/api/v1/customers/{id}/profile-with-accounts", customerId).header("Authorization", token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.customer.email").value("nora.nueva@example.test"));
        mvc.perform(get("/api/v1/audit-events").header("Authorization", token)).andExpect(status().isForbidden());
    }

    @Test
    void rejectsATakenUsernameOrEmailWithoutLeavingACustomer() throws Exception {
        mvc.perform(register("omar.uno", "Clave#Segura1", "omar.uno@example.test")).andExpect(status().isCreated());

        mvc.perform(register("omar.uno", "Clave#Segura1", "omar.dos@example.test"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("El nombre de usuario ya está en uso"));
        mvc.perform(register("omar.dos", "Clave#Segura1", "omar.uno@example.test"))
            .andExpect(status().isConflict());

        assertThat(jdbc.sql("SELECT COUNT(*) FROM customers WHERE email = 'omar.dos@example.test'")
            .query(Long.class).single()).isZero();
        assertThat(jdbc.sql("SELECT COUNT(*) FROM app_users WHERE username = 'omar.dos'")
            .query(Long.class).single()).isZero();
    }

    @Test
    void rejectsAWeakPasswordAndAnInvalidUsername() throws Exception {
        mvc.perform(register("X", "corta", "x@example.test"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[*].field").value(
                org.hamcrest.Matchers.containsInAnyOrder("username", "password")));
    }

    private static MockHttpServletRequestBuilder register(String username, String password, String email) {
        return post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
            {"username": "%s", "password": "%s", "name": "Usuario Nuevo", "email": "%s"}
            """.formatted(username, password, email));
    }
}
