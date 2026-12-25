package gt.edu.cunoc.banking.composition.profilewithaccounts;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gt.edu.cunoc.banking.FakeCustomers;
import gt.edu.cunoc.banking.FakeAccounts;
import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountSummary;
import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicLong;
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
class ProfileWithAccountsIT {

    private final AtomicLong ids = new AtomicLong();

    @Autowired
    private FakeAccounts accounts;

    @Autowired
    private FakeCustomers customers;

    @Autowired
    private MockMvc mvc;

    @Test
    void combinesTheCustomerProfileWithItsAccounts() throws Exception {
        long customerId = createCustomer("Sofia Mendez", "profile.ok@example.com");
        long checking = openAccount(customerId, "CHECKING");
        long savings = openAccount(customerId, "SAVINGS");

        mvc.perform(get("/api/v1/customers/{id}/profile-with-accounts", customerId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.customer.id").value(customerId))
            .andExpect(jsonPath("$.customer.name").value("Sofia Mendez"))
            .andExpect(jsonPath("$.customer.email").value("profile.ok@example.com"))
            .andExpect(jsonPath("$.accounts.length()").value(2))
            .andExpect(jsonPath("$.accounts[0].id").value(checking))
            .andExpect(jsonPath("$.accounts[0].type").value("CHECKING"))
            .andExpect(jsonPath("$.accounts[0].balance").value(0.00))
            .andExpect(jsonPath("$.accounts[1].id").value(savings))
            .andExpect(jsonPath("$.accounts[1].type").value("SAVINGS"));
    }

    @Test
    void returnsAnEmptyAccountListForACustomerWithoutAccounts() throws Exception {
        long customerId = createCustomer("Pedro Castillo", "profile.empty@example.com");

        mvc.perform(get("/api/v1/customers/{id}/profile-with-accounts", customerId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.customer.name").value("Pedro Castillo"))
            .andExpect(jsonPath("$.accounts.length()").value(0));
    }

    @Test
    void returnsNotFoundForMissingCustomer() throws Exception {
        mvc.perform(get("/api/v1/customers/{id}/profile-with-accounts", 999_999L))
            .andExpect(status().isNotFound())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value("Cliente no encontrado"))
            .andExpect(jsonPath("$.instance").value("/api/v1/customers/999999/profile-with-accounts"));
    }

    @Test
    void returnsAPartialProfileWhenAccountsAreUnavailable() throws Exception {
        long customerId = createCustomer("Perla Parcial", "perla.parcial@example.test");
        accounts.setAvailable(false);
        try {
            mvc.perform(get("/api/v1/customers/{id}/profile-with-accounts", customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customer.name").value("Perla Parcial"))
                .andExpect(jsonPath("$.accounts.length()").value(0))
                .andExpect(jsonPath("$.accountsAvailable").value(false));
        } finally {
            accounts.setAvailable(true);
        }
    }

    @Test
    void rejectsANonPositiveId() throws Exception {
        mvc.perform(get("/api/v1/customers/{id}/profile-with-accounts", -1L))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("id"))
            .andExpect(jsonPath("$.errors[0].message").value("El identificador debe ser positivo"));
    }

    private long createCustomer(String name, String email) {
        return customers.register(name, email).id();
    }

    private long openAccount(long customerId, String type) {
        long id = ids.incrementAndGet();
        accounts.open(customerId, new AccountSummary(id, type, new BigDecimal("0.00"), "GTQ", "ACTIVE"));
        return id;
    }
}
