package gt.edu.cunoc.banking.customers.core.moduleapi;

import gt.edu.cunoc.banking.shared.events.DomainEvent;
import java.time.Instant;

// Evento: un hecho del pasado que otros componentes pueden atender.
public record CustomerRegistered(Long customerId, String name, String email, Instant occurredAt)
        implements DomainEvent {
}
