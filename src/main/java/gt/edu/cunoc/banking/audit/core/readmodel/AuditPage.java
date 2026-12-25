package gt.edu.cunoc.banking.audit.core.readmodel;

import java.util.List;

public record AuditPage(List<AuditEntry> content, int page, int size, long totalElements) {
}
