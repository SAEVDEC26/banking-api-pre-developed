package gt.edu.cunoc.banking.audit.usecases.search.core;

public record SearchAuditQuery(String eventType, int page, int size) {
}
