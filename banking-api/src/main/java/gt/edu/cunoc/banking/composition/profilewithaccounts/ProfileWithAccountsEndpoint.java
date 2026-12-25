package gt.edu.cunoc.banking.composition.profilewithaccounts;

import gt.edu.cunoc.banking.accounts.core.moduleapi.AccountSummary;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerSummary;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ProfileWithAccountsEndpoint {
    private final ProfileWithAccountsComposition composition;

    ProfileWithAccountsEndpoint(ProfileWithAccountsComposition composition) {
        this.composition = composition;
    }

    @GetMapping(path = "/api/v{version}/customers/{id}/profile-with-accounts", version = "1")
    public ProfileWithAccountsResponse get(
            @PathVariable("id") @Positive(message = "El identificador debe ser positivo") Long id) {
        return ProfileWithAccountsWebMapper.toResponse(
            composition.execute(ProfileWithAccountsWebMapper.toQuery(id)));
    }

    private record ProfileWithAccountsResponse(CustomerResponse customer, List<AccountResponse> accounts,
            boolean accountsAvailable) {
    }

    private record CustomerResponse(Long id, String name, String email) {
    }

    private record AccountResponse(Long id, String type, BigDecimal balance, String currency, String status) {
    }

    private static final class ProfileWithAccountsWebMapper {
        private ProfileWithAccountsWebMapper() { }

        static ProfileWithAccountsQuery toQuery(Long customerId) {
            return new ProfileWithAccountsQuery(customerId);
        }

        static ProfileWithAccountsResponse toResponse(ProfileWithAccountsResult result) {
            CustomerSummary c = result.customer();
            return new ProfileWithAccountsResponse(
                new CustomerResponse(c.id(), c.name(), c.email()),
                result.accounts().stream().map(ProfileWithAccountsWebMapper::toResponse).toList(),
                result.accountsAvailable());
        }

        private static AccountResponse toResponse(AccountSummary a) {
            return new AccountResponse(a.id(), a.type(), a.balance(), a.currency(), a.status());
        }
    }
}
