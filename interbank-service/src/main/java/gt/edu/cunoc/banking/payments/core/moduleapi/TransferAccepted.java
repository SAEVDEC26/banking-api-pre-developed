package gt.edu.cunoc.banking.payments.core.moduleapi;

import gt.edu.cunoc.banking.shared.events.DomainEvent;
import java.time.Instant;
import java.util.UUID;

// El otro banco recibió el dinero: desde aquí ya no se puede deshacer. Lo consume accounts-service.
public record TransferAccepted(UUID transferId, Instant occurredAt) implements DomainEvent {
}
