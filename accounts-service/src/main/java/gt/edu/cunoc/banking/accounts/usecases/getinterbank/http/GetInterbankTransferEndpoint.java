package gt.edu.cunoc.banking.accounts.usecases.getinterbank.http;

import gt.edu.cunoc.banking.accounts.domain.Currency;
import gt.edu.cunoc.banking.accounts.domain.InterbankTransfer;
import gt.edu.cunoc.banking.accounts.domain.InterbankTransferStatus;
import gt.edu.cunoc.banking.accounts.usecases.getinterbank.core.GetInterbankTransferUseCase;
import gt.edu.cunoc.banking.shared.security.ResourceOwnership;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// Consulta del estado: el dueño de la cuenta o un cajero.
@RestController
class GetInterbankTransferEndpoint {

    private final GetInterbankTransferUseCase useCase;
    private final ResourceOwnership owner;

    GetInterbankTransferEndpoint(GetInterbankTransferUseCase useCase, ResourceOwnership owner) {
        this.useCase = useCase;
        this.owner = owner;
    }

    @GetMapping(path = "/api/v{version}/interbank-transfers/{id}", version = "1")
    public GetInterbankTransferResponse get(@PathVariable("id") UUID id, Authentication caller) {
        InterbankTransfer t = useCase.execute(id);
        if (!owner.isTeller(caller) && !owner.ownsCustomer(caller, t.getHolderId())) {
            throw new AccessDeniedException("La transferencia no pertenece al usuario");
        }
        return new GetInterbankTransferResponse(t.getId(), t.getAccountId(), t.getBankCode(), t.getTargetAccount(),
            t.getAmount().amount(), t.getAmount().currency(), t.getStatus(), t.getReason(), t.getCreatedAt(),
            t.getUpdatedAt());
    }

    private record GetInterbankTransferResponse(UUID id, Long sourceAccountId, String bankCode,
            String targetAccount, BigDecimal amount, Currency currency, InterbankTransferStatus status,
            String reason, Instant createdAt, Instant updatedAt) {
    }
}
