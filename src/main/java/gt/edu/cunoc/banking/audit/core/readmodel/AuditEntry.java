package gt.edu.cunoc.banking.audit.core.readmodel;

import java.time.Instant;

// payload es el evento en JSON, sin el correo del cliente. actor es el usuario que originó la operación.
public record AuditEntry(Long id, String eventType, String payload, String actor, String traceId,
        Instant occurredAt) {
}
