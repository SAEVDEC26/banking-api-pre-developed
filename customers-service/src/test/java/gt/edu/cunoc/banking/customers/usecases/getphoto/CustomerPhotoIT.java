package gt.edu.cunoc.banking.customers.usecases.getphoto;

import static gt.edu.cunoc.banking.TestTokens.customer;
import static gt.edu.cunoc.banking.TestTokens.teller;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import gt.edu.cunoc.banking.RustFsTestConfiguration;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

// Subir y descargar la fotografía de punta a punta: HTTP → caso de uso → S3 (RustFS en Testcontainers).
@SpringBootTest
@Import(RustFsTestConfiguration.class)
@AutoConfigureMockMvc
class CustomerPhotoIT {

    private static final byte[] PNG = Base64.getDecoder().decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==");

    @Autowired
    private MockMvc mvc;

    @Test
    void tellerUploadsAndOwnerDownloadsThePrivatePhoto() throws Exception {
        long id = createCustomer("foto.duena@example.com");

        mvc.perform(multipart("/api/v1/customers/{id}/photo", id)
                .file(new MockMultipartFile("file", "foto.png", "image/png", PNG))
                .with(teller()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.photoReference", startsWith("customers/" + id + "/")));

        mvc.perform(get("/api/v1/customers/{id}/photo", id).with(customer(id)))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.IMAGE_PNG))
            .andExpect(header().string("Cache-Control", "no-store"))
            .andExpect(content().bytes(PNG));
    }

    @Test
    void anotherCustomerCannotSeeThePhoto() throws Exception {
        long id = createCustomer("foto.ajena@example.com");

        mvc.perform(get("/api/v1/customers/{id}/photo", id).with(customer(id + 1000)))
            .andExpect(status().isForbidden());
    }

    @Test
    void withoutTokenIsUnauthorized() throws Exception {
        mvc.perform(get("/api/v1/customers/{id}/photo", 1))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void aCustomerWithoutPhotoIsNotFound() throws Exception {
        long id = createCustomer("sin.foto@example.com");

        mvc.perform(get("/api/v1/customers/{id}/photo", id).with(teller()))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("El cliente no tiene fotografía"));
    }

    private long createCustomer(String email) throws Exception {
        String body = mvc.perform(post("/api/v1/customers")
                .with(teller())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Cliente Foto", "email": "%s"}
                    """.formatted(email)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }
}
