package gt.edu.cunoc.banking.accounts.usecases.listbycustomer.http;

import gt.edu.cunoc.banking.accounts.core.readmodel.AccountDetails;
import gt.edu.cunoc.banking.accounts.domain.AccountStatus;
import gt.edu.cunoc.banking.accounts.domain.AccountType;
import gt.edu.cunoc.banking.accounts.domain.Currency;
import gt.edu.cunoc.banking.accounts.usecases.listbycustomer.core.ListAccountsByCustomerQuery;
import gt.edu.cunoc.banking.accounts.usecases.listbycustomer.core.ListAccountsByCustomerUseCase;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ListAccountsByCustomerEndpoint {
    private final ListAccountsByCustomerUseCase useCase;

    ListAccountsByCustomerEndpoint(ListAccountsByCustomerUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping(path = "/api/v{version}/customers/{id}/accounts", version = "1")
    public List<ListAccountsByCustomerResponse> list(@PathVariable("id") @Positive(message = "El identificador debe ser positivo") Long id) {
        return ListAccountsByCustomerWebMapper.toResponse(
            useCase.execute(ListAccountsByCustomerWebMapper.toQuery(id)));
    }

    private record ListAccountsByCustomerResponse(
        Long id, Long customerId, AccountType type, BigDecimal balance, BigDecimal available, Currency currency,
        AccountStatus status
    ) {
    }

    private static final class ListAccountsByCustomerWebMapper {
        private ListAccountsByCustomerWebMapper() { }

        static ListAccountsByCustomerQuery toQuery(Long customerId) {
            return new ListAccountsByCustomerQuery(customerId);
        }

        static List<ListAccountsByCustomerResponse> toResponse(List<AccountDetails> accounts) {
            return accounts.stream()
                .map(a -> new ListAccountsByCustomerResponse(a.id(), a.customerId(), a.type(), a.balance(),
                    a.available(), a.currency(), a.status()))
                .toList();
        }
    }
}
