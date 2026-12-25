package gt.edu.cunoc.banking.accounts.usecases.changestatus.http;

import gt.edu.cunoc.banking.accounts.domain.AccountStatus;
import gt.edu.cunoc.banking.accounts.usecases.changestatus.core.ChangeAccountStatusCommand;
import gt.edu.cunoc.banking.accounts.usecases.changestatus.core.ChangeAccountStatusResult;
import gt.edu.cunoc.banking.accounts.usecases.changestatus.core.ChangeAccountStatusUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// PUT: se envía el estado deseado; repetir la petición deja la cuenta igual.
@RestController
class ChangeAccountStatusEndpoint {

    private final ChangeAccountStatusUseCase useCase;

    ChangeAccountStatusEndpoint(ChangeAccountStatusUseCase useCase) {
        this.useCase = useCase;
    }

    @PutMapping(path = "/api/v{version}/accounts/{id}/status", version = "1")
    public ChangeAccountStatusResponse change(
            @PathVariable("id") @Positive(message = "El identificador debe ser positivo") Long id,
            @Valid @RequestBody ChangeAccountStatusRequest request) {
        ChangeAccountStatusResult result = useCase.execute(new ChangeAccountStatusCommand(id, request.status()));
        return new ChangeAccountStatusResponse(result.id(), result.status());
    }

    private record ChangeAccountStatusRequest(
        @NotNull(message = "El estado es obligatorio") AccountStatus status
    ) {
    }

    private record ChangeAccountStatusResponse(Long id, AccountStatus status) {
    }
}
