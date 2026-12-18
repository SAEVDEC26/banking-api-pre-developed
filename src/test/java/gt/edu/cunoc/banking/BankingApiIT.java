package gt.edu.cunoc.banking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "TELLER")   // estas pruebas actúan como cajero; las de dueño usan TestTokens
@ExtendWith(OutputCaptureExtension.class)
class BankingApiIT {

    private static final byte[] PNG = java.util.Base64.getDecoder().decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==");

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
            .andExpect(jsonPath("$.paths['/api/v1/customers']").exists());
    }

    @Test
    void registersCustomerAndSendsWelcomeEmail(CapturedOutput output) throws Exception {
        Long id = createCustomer("Ana Lopez", "ANA.LOPEZ@EXAMPLE.COM");

        mvc.perform(get("/api/v1/customers/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Ana Lopez"))
            .andExpect(jsonPath("$.email").value("ana.lopez@example.com"))
            .andExpect(jsonPath("$.photoReference").doesNotExist());

        mvc.perform(get("/api/v1/customers").param("name", "Ana Lopez"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[?(@.id == %d)]", id).exists());

        assertThat(output.getOut()).contains("[EMAIL SIMULADO] Bienvenida a a***@example.com");
    }

    @Test
    void rejectsInvalidCustomer() throws Exception {
        mvc.perform(post("/api/v1/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "", "email": "no-es-correo"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.title").value("Datos de entrada inválidos"))
            .andExpect(jsonPath("$.instance").value("/api/v1/customers"))
            .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("name", "email")))
            .andExpect(jsonPath("$.errors[?(@.field == 'email')].message")
                .value("El correo no tiene un formato válido"));
    }

    @Test
    void rejectsDuplicateEmail() throws Exception {
        createCustomer("Bruno Diaz", "bruno.diaz@example.com");

        mvc.perform(post("/api/v1/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Bruno Duplicado", "email": "Bruno.Diaz@Example.com"}
                    """))
            .andExpect(status().isConflict())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.type").value("https://banking.example/problems/conflict"))
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.detail").value("El correo ya esta registrado: bruno.diaz@example.com"));
    }

    @Test
    void returnsNotFoundForMissingCustomer() throws Exception {
        mvc.perform(get("/api/v1/customers/{id}", 999))
            .andExpect(status().isNotFound())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.detail").value("Cliente no encontrado"))
            .andExpect(jsonPath("$.instance").value("/api/v1/customers/999"));
    }

    @Test
    void rejectsInvalidCustomerIdentifiers() throws Exception {
        mvc.perform(get("/api/v1/customers/{id}", "abc"))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value("El parámetro 'id' no tiene un valor válido"));

        mvc.perform(get("/api/v1/customers/{id}", -1))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errors[0].field").value("id"))
            .andExpect(jsonPath("$.errors[0].message").value("El identificador debe ser positivo"));
    }

    @Test
    void listsCustomersByPageWithFilterAndSort() throws Exception {
        createCustomer("Paginado Carmen", "paginado.carmen@example.com");
        createCustomer("Paginado Alba", "paginado.alba@example.com");
        createCustomer("Paginado Beto", "paginado.beto@example.com");

        mvc.perform(get("/api/v1/customers")
                .param("name", "paginado").param("sort", "name,asc").param("size", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(2))
            .andExpect(jsonPath("$.content[0].name").value("Paginado Alba"))
            .andExpect(jsonPath("$.content[1].name").value("Paginado Beto"))
            .andExpect(jsonPath("$.page.size").value(2))
            .andExpect(jsonPath("$.page.number").value(0))
            .andExpect(jsonPath("$.page.totalElements").value(3))
            .andExpect(jsonPath("$.page.totalPages").value(2));

        mvc.perform(get("/api/v1/customers")
                .param("name", "PAGINADO").param("sort", "name,asc").param("size", "2").param("page", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].name").value("Paginado Carmen"));
    }

    @Test
    void rejectsInvalidPaginationParameters() throws Exception {
        mvc.perform(get("/api/v1/customers").param("size", "500"))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errors[0].field").value("size"))
            .andExpect(jsonPath("$.errors[0].message").value("El tamaño de página debe ser como máximo 100"));

        mvc.perform(get("/api/v1/customers").param("sort", "email,asc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("sort"));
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

    @Test
    void uploadsPhotoAsMockReference(CapturedOutput output) throws Exception {
        Long id = createCustomer("Diego Ruiz", "diego.ruiz@example.com");
        MockMultipartFile photo = new MockMultipartFile("file", "foto.png", "image/png", PNG);

        mvc.perform(multipart("/api/v1/customers/{id}/photo", id).file(photo))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.photoReference", startsWith("mock://customers/" + id + "/")));

        assertThat(output.getOut()).contains("[IMAGEN SIMULADA] cliente=" + id + " tipo=image/png");
    }

    @Test
    void rejectsInvalidPhoto() throws Exception {
        Long id = createCustomer("Elena Paz", "elena.paz@example.com");

        mvc.perform(multipart("/api/v1/customers/{id}/photo", id)
                .file(new MockMultipartFile("file", "nota.txt", "text/plain", "texto".getBytes())))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value("Solo se aceptan PNG y JPEG"));

        mvc.perform(multipart("/api/v1/customers/{id}/photo", id)
                .file(new MockMultipartFile("file", "vacia.png", "image/png", new byte[0])))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("Imagen vacia o superior a 2 MB"));

        mvc.perform(multipart("/api/v1/customers/{id}/photo", 999)
                .file(new MockMultipartFile("file", "foto.png", "image/png", PNG)))
            .andExpect(status().isNotFound());
    }

    private Long createCustomer(String name, String email) throws Exception {
        String location = mvc.perform(post("/api/v1/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "%s", "email": "%s"}
                    """.formatted(name, email)))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", startsWith("/api/v1/customers/")))
            .andReturn()
            .getResponse()
            .getHeader("Location");
        return Long.valueOf(location.substring(location.lastIndexOf('/') + 1));
    }
}
