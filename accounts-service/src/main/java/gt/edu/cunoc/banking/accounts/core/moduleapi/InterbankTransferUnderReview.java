package gt.edu.cunoc.banking.accounts.core.moduleapi;

import gt.edu.cunoc.banking.shared.events.DomainEvent;
import java.time.Instant;
import java.util.UUID;

// Necesita que una persona la revise: los fondos siguen retenidos.
public record InterbankTransferUnderReview(UUID transferId, Long accountId, String reason, Instant occurredAt)
        implements DomainEvent {
}
