package gt.edu.cunoc.banking.accounts.usecases.requestinterbank.http;

import gt.edu.cunoc.banking.accounts.domain.InterbankTransfer;
import gt.edu.cunoc.banking.accounts.domain.InterbankTransferStatus;
import gt.edu.cunoc.banking.accounts.usecases.requestinterbank.core.RequestInterbankTransferCommand;
import gt.edu.cunoc.banking.accounts.usecases.requestinterbank.core.RequestInterbankTransferUseCase;
import gt.edu.cunoc.banking.shared.security.ResourceOwnership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

// 202: la petición se aceptó, pero la transferencia no ha terminado. Location dice dónde consultar su estado.
@RestController
class RequestInterbankTransferEndpoint {

    private final RequestInterbankTransferUseCase useCase;
    private final ResourceOwnership owner;

    RequestInterbankTransferEndpoint(RequestInterbankTransferUseCase useCase, ResourceOwnership owner) {
        this.useCase = useCase;
        this.owner = owner;
    }

    @PostMapping(path = "/api/v{version}/interbank-transfers", version = "1")
    public ResponseEntity<RequestInterbankTransferResponse> request(
            @RequestHeader("Idempotency-Key") @Pattern(regexp = "[A-Za-z0-9-]{8,64}",
                message = "La clave de idempotencia admite de 8 a 64 letras, dígitos o guiones") String idempotencyKey,
            @Valid @RequestBody RequestInterbankTransferRequest request, Authentication caller) {
        if (!owner.ownsAccount(caller, request.sourceAccountId())) {
            throw new AccessDeniedException("La cuenta de origen no pertenece al usuario");
        }
        InterbankTransfer transfer = useCase.execute(new RequestInterbankTransferCommand(request.sourceAccountId(),
            request.bankCode(), request.targetAccount(), request.amount(), idempotencyKey)).transfer();
        return ResponseEntity.accepted()
            .location(URI.create("/api/v1/interbank-transfers/" + transfer.getId()))
            .body(new RequestInterbankTransferResponse(transfer.getId(), transfer.getStatus()));
    }

    private record RequestInterbankTransferRequest(
        @NotNull(message = "La cuenta de origen es obligatoria")
        @Positive(message = "El identificador de la cuenta de origen debe ser positivo")
        Long sourceAccountId,

        @NotNull(message = "El banco de destino es obligatorio")
        @Pattern(regexp = "[A-Z]{3,10}", message = "El código del banco tiene de 3 a 10 letras mayúsculas")
        String bankCode,

        @NotNull(message = "La cuenta de destino es obligatoria")
        @Pattern(regexp = "[0-9]{6,20}", message = "La cuenta de destino tiene de 6 a 20 dígitos")
        String targetAccount,

        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto debe ser mayor que cero")
        @Digits(integer = 17, fraction = 2, message = "El monto admite como máximo dos decimales")
        BigDecimal amount
    ) {
    }

    private record RequestInterbankTransferResponse(UUID id, InterbankTransferStatus status) {
    }
}
