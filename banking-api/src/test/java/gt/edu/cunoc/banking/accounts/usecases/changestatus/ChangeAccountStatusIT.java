package gt.edu.cunoc.banking.accounts.usecases.changestatus;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import gt.edu.cunoc.banking.TestTokens;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "TELLER")
class ChangeAccountStatusIT {

    @Autowired
    private MockMvc mvc;

    @Test
    void aBlockedAccountDoesNotAcceptDeposits() throws Exception {
        String customer = mvc.perform(post("/api/v1/customers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"Cliente Estado\", \"email\": \"cliente.estado@example.test\"}"))
            .andReturn().getResponse().getContentAsString();
        Integer customerId = JsonPath.read(customer, "$.id");
        String opened = mvc.perform(post("/api/v1/accounts").contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\": %d, \"type\": \"SAVINGS\"}".formatted(customerId)))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andReturn().getResponse().getContentAsString();
        Integer account = JsonPath.read(opened, "$.id");

        mvc.perform(changeTo(account, "BLOCKED"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("BLOCKED"));

        mvc.perform(post("/api/v1/accounts/{id}/deposits", account).header("Idempotency-Key", "dep-bloqueada-1")
                .contentType(MediaType.APPLICATION_JSON).content("{\"amount\": 10}"))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("La cuenta está bloqueada"));
        mvc.perform(get("/api/v1/customers/{id}/accounts", customerId))
            .andExpect(jsonPath("$[0].status").value("BLOCKED"));
    }

    @Test
    void rejectsUnknownAccountsAndUnknownStatuses() throws Exception {
        mvc.perform(changeTo(999_999, "BLOCKED")).andExpect(status().isNotFound());
        mvc.perform(changeTo(1, "PAUSED")).andExpect(status().isBadRequest());
        mvc.perform(changeTo(1, "BLOCKED").with(TestTokens.customer(1))).andExpect(status().isForbidden());
    }

    private static MockHttpServletRequestBuilder changeTo(long account, String status) {
        return put("/api/v1/accounts/{id}/status", account).contentType(MediaType.APPLICATION_JSON)
            .content("{\"status\": \"%s\"}".formatted(status));
    }
}
