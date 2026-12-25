package gt.edu.cunoc.banking.customers.usecases.get.http;

import gt.edu.cunoc.banking.customers.core.readmodel.CustomerDetails;
import gt.edu.cunoc.banking.customers.usecases.get.core.GetCustomerQuery;
import gt.edu.cunoc.banking.customers.usecases.get.core.GetCustomerUseCase;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class GetCustomerEndpoint {
    private final GetCustomerUseCase useCase;

    GetCustomerEndpoint(GetCustomerUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping(path = "/api/v{version}/customers/{id}", version = "1")
    public GetCustomerResponse get(@PathVariable("id") @Positive(message = "El identificador debe ser positivo") Long id) {
        return GetCustomerWebMapper.toResponse(useCase.execute(GetCustomerWebMapper.toQuery(id)));
    }

    private record GetCustomerResponse(Long id, String name, String email, String photoReference) {
    }

    private static final class GetCustomerWebMapper {
        private GetCustomerWebMapper() { }

        static GetCustomerQuery toQuery(Long id) {
            return new GetCustomerQuery(id);
        }

        static GetCustomerResponse toResponse(CustomerDetails details) {
            return new GetCustomerResponse(details.id(), details.name(),
                details.email(), details.photoReference());
        }
    }
}
