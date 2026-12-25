package gt.edu.cunoc.banking.payments.core.moduleapi;

import gt.edu.cunoc.banking.shared.events.DomainEvent;
import java.time.Instant;
import java.util.UUID;

// Rechazo definitivo: el dinero no salió y accounts-service puede liberar los fondos.
public record TransferRejected(UUID transferId, String reason, Instant occurredAt) implements DomainEvent {
}
