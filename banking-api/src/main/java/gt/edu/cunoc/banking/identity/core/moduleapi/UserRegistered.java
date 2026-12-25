package gt.edu.cunoc.banking.identity.core.moduleapi;

import gt.edu.cunoc.banking.shared.events.DomainEvent;
import java.time.Instant;

// Evento público de identity: un cliente creó su propio usuario.
public record UserRegistered(String username, Long customerId, Instant occurredAt) implements DomainEvent {
}
