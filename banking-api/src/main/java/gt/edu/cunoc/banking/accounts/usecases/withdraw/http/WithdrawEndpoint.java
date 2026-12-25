package gt.edu.cunoc.banking.accounts.usecases.withdraw.http;

import gt.edu.cunoc.banking.accounts.domain.Currency;
import gt.edu.cunoc.banking.accounts.usecases.withdraw.core.WithdrawCommand;
import gt.edu.cunoc.banking.accounts.usecases.withdraw.core.WithdrawResult;
import gt.edu.cunoc.banking.accounts.usecases.withdraw.core.WithdrawUseCase;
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

// 201 cuando se aplica el retiro; 200 cuando la clave ya se había usado para esta misma operación.
@RestController
class WithdrawEndpoint {

    private final WithdrawUseCase useCase;

    WithdrawEndpoint(WithdrawUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping(path = "/api/v{version}/accounts/{id}/withdrawals", version = "1")
    public ResponseEntity<WithdrawResponse> withdraw(
            @PathVariable("id") @Positive(message = "El identificador debe ser positivo") Long id,
            @RequestHeader("Idempotency-Key") @Pattern(regexp = "[A-Za-z0-9-]{8,64}",
                message = "La clave de idempotencia admite de 8 a 64 letras, dígitos o guiones") String idempotencyKey,
            @Valid @RequestBody WithdrawRequest request) {
        WithdrawResult result = useCase.execute(new WithdrawCommand(id, request.amount(), idempotencyKey));
        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED)
            .body(WithdrawWebMapper.toResponse(result));
    }

    private record WithdrawRequest(
        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto debe ser mayor que cero")
        @Digits(integer = 17, fraction = 2, message = "El monto admite como máximo dos decimales")
        BigDecimal amount
    ) {
    }

    private record WithdrawResponse(Long movementId, Long accountId, BigDecimal amount, BigDecimal balance,
            Currency currency, Instant occurredAt) {
    }

    private static final class WithdrawWebMapper {

        private WithdrawWebMapper() { }

        static WithdrawResponse toResponse(WithdrawResult result) {
            return new WithdrawResponse(result.movementId(), result.accountId(), result.amount(),
                result.balance(), result.currency(), result.occurredAt());
        }
    }
}
