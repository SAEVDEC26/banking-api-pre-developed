package gt.edu.cunoc.banking.notifications.core.event;

import java.time.Instant;

// Lo que este servicio lee de CustomerRegistered y CustomerUpdated. Es una clase propia: si customers agrega
// campos, aquí no cambia nada.
public record CustomerSnapshot(Long customerId, String name, String email, Instant occurredAt) {
}
