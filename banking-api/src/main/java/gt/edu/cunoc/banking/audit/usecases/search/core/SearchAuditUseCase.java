package gt.edu.cunoc.banking.audit.usecases.search.core;

import gt.edu.cunoc.banking.audit.core.port.out.IAuditLog;
import gt.edu.cunoc.banking.audit.core.readmodel.AuditPage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SearchAuditUseCase {

    private final IAuditLog auditLog;

    public SearchAuditUseCase(IAuditLog auditLog) {
        this.auditLog = auditLog;
    }

    @Transactional(readOnly = true)
    public AuditPage execute(SearchAuditQuery query) {
        return auditLog.find(query.eventType(), query.page(), query.size());
    }
}
