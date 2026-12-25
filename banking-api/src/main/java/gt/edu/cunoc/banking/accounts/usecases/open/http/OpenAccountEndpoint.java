package gt.edu.cunoc.banking.accounts.usecases.open.http;

import gt.edu.cunoc.banking.accounts.domain.AccountStatus;
import gt.edu.cunoc.banking.accounts.domain.AccountType;
import gt.edu.cunoc.banking.accounts.domain.Currency;
import gt.edu.cunoc.banking.accounts.usecases.open.core.OpenAccountCommand;
import gt.edu.cunoc.banking.accounts.usecases.open.core.OpenAccountResult;
import gt.edu.cunoc.banking.accounts.usecases.open.core.OpenAccountUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// 201 sin cabecera Location: no existe una ruta de detalle de cuenta.
@RestController
class OpenAccountEndpoint {
    private final OpenAccountUseCase useCase;

    OpenAccountEndpoint(OpenAccountUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping(path = "/api/v{version}/accounts", version = "1")
    public ResponseEntity<OpenAccountResponse> open(@Valid @RequestBody OpenAccountRequest request) {
        OpenAccountResponse body = OpenAccountWebMapper.toResponse(
            useCase.execute(OpenAccountWebMapper.toCommand(request)));
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    private record OpenAccountRequest(
        @NotNull(message = "El cliente es obligatorio")
        @Positive(message = "El identificador del cliente debe ser positivo")
        Long customerId,

        @NotNull(message = "El tipo de cuenta es obligatorio")
        AccountType type,

        Currency currency   // opcional: GTQ si se omite
    ) {
    }

    private record OpenAccountResponse(Long id, Long customerId, AccountType type, BigDecimal balance,
            Currency currency, AccountStatus status) {
    }

    private static final class OpenAccountWebMapper {
        private OpenAccountWebMapper() { }

        static OpenAccountCommand toCommand(OpenAccountRequest request) {
            return new OpenAccountCommand(request.customerId(), request.type(),
                request.currency() == null ? Currency.GTQ : request.currency());
        }

        static OpenAccountResponse toResponse(OpenAccountResult result) {
            return new OpenAccountResponse(result.id(), result.customerId(),
                result.type(), result.balance(), result.currency(), result.status());
        }
    }
}
