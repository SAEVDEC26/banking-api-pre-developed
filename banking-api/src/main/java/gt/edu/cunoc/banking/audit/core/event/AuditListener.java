package gt.edu.cunoc.banking.audit.core.event;

import gt.edu.cunoc.banking.audit.core.port.out.IAuditLog;
import gt.edu.cunoc.banking.audit.core.readmodel.AuditEntry;
import gt.edu.cunoc.banking.shared.events.DomainEvent;
import org.slf4j.MDC;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

// Un solo suscriptor para todos los eventos de negocio: un evento nuevo queda registrado sin tocar esta clase.
// Corre en el hilo de la petición, después del commit: por eso el usuario y el traceId siguen disponibles.
@Component
class AuditListener {

    private final IAuditLog auditLog;
    private final JsonMapper json;

    AuditListener(IAuditLog auditLog, JsonMapper json) {
        this.auditLog = auditLog;
        this.json = json;
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void on(DomainEvent event) {
        ObjectNode payload = json.valueToTree(event);
        payload.remove("email");   // dato personal: quien consulte la bitácora no lo necesita
        auditLog.append(new AuditEntry(null, event.getClass().getSimpleName(), payload.toString(),
            currentUser(), MDC.get("traceId"), event.occurredAt()));
    }

    private static String currentUser() {
        Authentication caller = SecurityContextHolder.getContext().getAuthentication();
        return caller == null || caller instanceof AnonymousAuthenticationToken ? "anónimo" : caller.getName();
    }
}
