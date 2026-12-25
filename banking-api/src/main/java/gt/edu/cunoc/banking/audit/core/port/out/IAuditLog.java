package gt.edu.cunoc.banking.audit.core.port.out;

import gt.edu.cunoc.banking.audit.core.readmodel.AuditEntry;
import gt.edu.cunoc.banking.audit.core.readmodel.AuditPage;

// Solo agrega y consulta: la bitácora no se modifica ni se borra desde la aplicación.
public interface IAuditLog {

    void append(AuditEntry entry);

    // eventType null: todos los tipos. Del más reciente al más antiguo.
    AuditPage find(String eventType, int page, int size);
}
