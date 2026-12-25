package gt.edu.cunoc.banking.audit.core.event;

import gt.edu.cunoc.banking.audit.core.port.out.IAuditLog;
import gt.edu.cunoc.banking.audit.core.readmodel.AuditEntry;
import gt.edu.cunoc.banking.shared.messaging.EventEnvelope;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.node.ObjectNode;

// Un solo suscriptor para todos los eventos de negocio: un evento nuevo queda registrado sin tocar esta clase.
@Component
public class AuditListener {

    private final IAuditLog auditLog;

    AuditListener(IAuditLog auditLog) {
        this.auditLog = auditLog;
    }

    @Transactional
    public void on(EventEnvelope event) {
        ObjectNode payload = event.payload().deepCopy().asObject();
        payload.remove("email");   // dato personal: quien consulte la bitácora no lo necesita
        auditLog.append(new AuditEntry(null, event.eventType(), payload.toString(), event.actor(),
            event.correlationId(), event.occurredAt()));
    }
}
