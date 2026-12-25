package gt.edu.cunoc.banking;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "TELLER")   // estas pruebas actúan como cajero; las de dueño usan TestTokens
class BankingApiIT {

    @Autowired
    private FakeCustomers customers;

    @Autowired
    private MockMvc mvc;

    @Test
    void statusIsOk() throws Exception {
        mvc.perform(get("/api/v1/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ok"))
            .andExpect(jsonPath("$.service").value("banking-api"));
    }

    @Test
    void exposesGeneratedOpenApi() throws Exception {
        mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.paths['/api/v1/accounts']").exists());
    }

    @Test
    void opensAndListsAccounts() throws Exception {
        Long id = createCustomer("Carla Mendez", "carla.mendez@example.com");

        mvc.perform(post("/api/v1/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerId": %d, "type": "SAVINGS"}
                    """.formatted(id)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.customerId").value(id))
            .andExpect(jsonPath("$.type").value("SAVINGS"))
            .andExpect(content().string(containsString("\"balance\":0.00")));

        mvc.perform(post("/api/v1/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerId": %d, "type": "CHECKING"}
                    """.formatted(id)))
            .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/customers/{id}/accounts", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[0].type").value("SAVINGS"))
            .andExpect(jsonPath("$[1].type").value("CHECKING"));
    }

    @Test
    void rejectsAccountForMissingCustomerOrInvalidType() throws Exception {
        mvc.perform(post("/api/v1/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerId": 999, "type": "SAVINGS"}
                    """))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Cliente no encontrado"));

        mvc.perform(post("/api/v1/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerId": 1}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errors[0].field").value("type"))
            .andExpect(jsonPath("$.errors[0].message").value("El tipo de cuenta es obligatorio"));

        mvc.perform(post("/api/v1/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerId": 1, "type": "PLATINUM"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.type").value("https://banking.example/problems/malformed-body"));

        mvc.perform(get("/api/v1/customers/{id}/accounts", 999))
            .andExpect(status().isNotFound());
    }

    private Long createCustomer(String name, String email) {
        return customers.register(name, email).id();
    }
}
