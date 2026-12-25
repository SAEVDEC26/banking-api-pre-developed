package gt.edu.cunoc.banking.accounts.core.moduleapi;

import gt.edu.cunoc.banking.shared.events.DomainEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// SAGA, paso 1 hecho: los fondos están retenidos. interbank-service lo consume y envía el pago.
public record FundsHeld(UUID transferId, Long accountId, Long holderId, String bankCode, String targetAccount,
        BigDecimal amount, String currency, Instant occurredAt) implements DomainEvent {
}
