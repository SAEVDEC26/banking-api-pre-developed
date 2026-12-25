package gt.edu.cunoc.banking.accounts.usecases.deposit.http;

import gt.edu.cunoc.banking.accounts.domain.Currency;
import gt.edu.cunoc.banking.accounts.usecases.deposit.core.DepositCommand;
import gt.edu.cunoc.banking.accounts.usecases.deposit.core.DepositResult;
import gt.edu.cunoc.banking.accounts.usecases.deposit.core.DepositUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

// 201 cuando se aplica el depósito; 200 cuando la clave ya se había usado para esta misma operación.
@RestController
class DepositEndpoint {

    private final DepositUseCase useCase;

    DepositEndpoint(DepositUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping(path = "/api/v{version}/accounts/{id}/deposits", version = "1")
    public ResponseEntity<DepositResponse> deposit(
            @PathVariable("id") @Positive(message = "El identificador debe ser positivo") Long id,
            @RequestHeader("Idempotency-Key") @Pattern(regexp = "[A-Za-z0-9-]{8,64}",
                message = "La clave de idempotencia admite de 8 a 64 letras, dígitos o guiones") String idempotencyKey,
            @Valid @RequestBody DepositRequest request) {
        DepositResult result = useCase.execute(new DepositCommand(id, request.amount(), idempotencyKey));
        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED)
            .body(DepositWebMapper.toResponse(result));
    }

    private record DepositRequest(
        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto debe ser mayor que cero")
        @Digits(integer = 17, fraction = 2, message = "El monto admite como máximo dos decimales")
        BigDecimal amount
    ) {
    }

    private record DepositResponse(Long movementId, Long accountId, BigDecimal amount, BigDecimal balance,
            Currency currency, Instant occurredAt) {
    }

    private static final class DepositWebMapper {

        private DepositWebMapper() { }

        static DepositResponse toResponse(DepositResult result) {
            return new DepositResponse(result.movementId(), result.accountId(), result.amount(),
                result.balance(), result.currency(), result.occurredAt());
        }
    }
}
