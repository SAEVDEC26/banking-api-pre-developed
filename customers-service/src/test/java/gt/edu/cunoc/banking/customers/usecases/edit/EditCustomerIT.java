package gt.edu.cunoc.banking.customers.usecases.edit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.security.test.context.support.WithMockUser;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "TELLER")   // estas pruebas actúan como cajero; las de dueño usan TestTokens
class EditCustomerIT {

    @Autowired
    private MockMvc mvc;

    @Test
    void editsNameAndEmailWithTheSameNormalizationAsCreate() throws Exception {
        long id = createCustomer("Ana Lopez", "edit.ok@example.com");

        mvc.perform(edit(id, "  Ana Barrios  ", "EDIT.NEW@EXAMPLE.COM"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.name").value("Ana Barrios"))
            .andExpect(jsonPath("$.email").value("edit.new@example.com"));

        mvc.perform(get("/api/v1/customers/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Ana Barrios"))
            .andExpect(jsonPath("$.email").value("edit.new@example.com"));
    }

    @Test
    void keepsTheSameEmailWhenOnlyTheNameChanges() throws Exception {
        long id = createCustomer("Luis Perez", "edit.same@example.com");

        mvc.perform(edit(id, "Luis Pérez", "EDIT.SAME@example.com"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Luis Pérez"))
            .andExpect(jsonPath("$.email").value("edit.same@example.com"));
    }

    @Test
    void rejectsAnEmailThatBelongsToAnotherCustomer() throws Exception {
        createCustomer("Marta Diaz", "edit.taken@example.com");
        long id = createCustomer("Jose Ruiz", "edit.owner@example.com");

        mvc.perform(edit(id, "Jose Ruiz", "edit.taken@example.com"))
            .andExpect(status().isConflict())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value("El correo ya esta registrado: edit.taken@example.com"));

        mvc.perform(get("/api/v1/customers/{id}", id))
            .andExpect(jsonPath("$.email").value("edit.owner@example.com"));
    }

    @Test
    void returnsNotFoundForMissingCustomer() throws Exception {
        mvc.perform(edit(999_999L, "Nadie", "edit.nobody@example.com"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Cliente no encontrado"))
            .andExpect(jsonPath("$.instance").value("/api/v1/customers/999999"));
    }

    @Test
    void rejectsInvalidInput() throws Exception {
        mvc.perform(edit(1L, " ", "no-es-correo"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.length()").value(2));

        mvc.perform(edit(-1L, "Ana", "edit.negative@example.com"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("id"))
            .andExpect(jsonPath("$.errors[0].message").value("El identificador debe ser positivo"));
    }

    private RequestBuilder edit(long id, String name, String email) {
        return put("/api/v1/customers/{id}", id)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"name": "%s", "email": "%s"}
                """.formatted(name, email));
    }

    private long createCustomer(String name, String email) throws Exception {
        String body = mvc.perform(post("/api/v1/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "%s", "email": "%s"}
                    """.formatted(name, email)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }
}
