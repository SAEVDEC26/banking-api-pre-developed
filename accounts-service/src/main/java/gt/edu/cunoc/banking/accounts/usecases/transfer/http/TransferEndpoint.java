package gt.edu.cunoc.banking.accounts.usecases.transfer.http;

import gt.edu.cunoc.banking.accounts.domain.Currency;
import gt.edu.cunoc.banking.accounts.usecases.transfer.core.TransferCommand;
import gt.edu.cunoc.banking.accounts.usecases.transfer.core.TransferResult;
import gt.edu.cunoc.banking.accounts.usecases.transfer.core.TransferUseCase;
import gt.edu.cunoc.banking.shared.security.ResourceOwnership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// 201 sin cabecera Location: no existe una ruta de detalle de transferencia.
@RestController
class TransferEndpoint {

    private final TransferUseCase useCase;
    private final ResourceOwnership owner;

    TransferEndpoint(TransferUseCase useCase, ResourceOwnership owner) {
        this.useCase = useCase;
        this.owner = owner;
    }

    @PostMapping(path = "/api/v{version}/transfers", version = "1")
    public ResponseEntity<TransferResponse> transfer(@Valid @RequestBody TransferRequest request,
                                                     Authentication caller) {
        // La cuenta de origen viene en el cuerpo: la regla de dueño no se puede declarar en SecurityConfig.
        if (!owner.ownsAccount(caller, request.sourceAccountId())) {
            throw new AccessDeniedException("La cuenta de origen no pertenece al usuario");
        }
        TransferResponse body = TransferWebMapper.toResponse(
            useCase.execute(TransferWebMapper.toCommand(request)));
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    private record TransferRequest(
        @NotNull(message = "La cuenta de origen es obligatoria")
        @Positive(message = "El identificador de la cuenta de origen debe ser positivo")
        Long sourceAccountId,

        @NotNull(message = "La cuenta de destino es obligatoria")
        @Positive(message = "El identificador de la cuenta de destino debe ser positivo")
        Long targetAccountId,

        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto debe ser mayor que cero")
        @Digits(integer = 17, fraction = 2, message = "El monto admite como máximo dos decimales")
        BigDecimal amount
    ) {

        // Regla de forma: depende solo de la entrada, no de datos guardados.
        @AssertTrue(message = "La cuenta de origen y la de destino deben ser distintas")
        public boolean isDifferentAccounts() {
            return sourceAccountId == null || !sourceAccountId.equals(targetAccountId);
        }
    }

    private record TransferResponse(UUID transferId, Long sourceAccountId, BigDecimal sourceBalance,
            Long targetAccountId, BigDecimal targetBalance, BigDecimal amount, Currency currency,
            BigDecimal creditedAmount, Currency creditedCurrency, BigDecimal exchangeRate, Instant occurredAt) {
    }

    private static final class TransferWebMapper {

        private TransferWebMapper() { }

        static TransferCommand toCommand(TransferRequest request) {
            return new TransferCommand(request.sourceAccountId(), request.targetAccountId(), request.amount());
        }

        static TransferResponse toResponse(TransferResult result) {
            return new TransferResponse(result.transferId(), result.sourceAccountId(), result.sourceBalance(),
                result.targetAccountId(), result.targetBalance(), result.amount(), result.currency(),
                result.creditedAmount(), result.creditedCurrency(), result.exchangeRate(), result.occurredAt());
        }
    }
}
