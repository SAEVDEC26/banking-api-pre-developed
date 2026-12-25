package gt.edu.cunoc.banking.shared.events;

import java.time.Instant;

// Un hecho de negocio que ya ocurrió. Lo implementan los eventos que cada módulo publica en su moduleapi;
// permite escuchar todos (la bitácora) sin conocer cada tipo.
public interface DomainEvent {

    Instant occurredAt();
}
