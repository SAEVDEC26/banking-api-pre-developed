package gt.edu.cunoc.banking.customers.core.moduleapi;

import gt.edu.cunoc.banking.shared.events.DomainEvent;
import java.time.Instant;

// Evento: cambió el nombre o el correo. Lleva los valores nuevos para que otros actualicen su copia.
public record CustomerUpdated(Long customerId, String name, String email, Instant occurredAt)
        implements DomainEvent {
}
