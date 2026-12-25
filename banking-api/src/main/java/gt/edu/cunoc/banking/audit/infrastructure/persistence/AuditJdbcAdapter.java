package gt.edu.cunoc.banking.audit.infrastructure.persistence;

import gt.edu.cunoc.banking.audit.core.port.out.IAuditLog;
import gt.edu.cunoc.banking.audit.core.readmodel.AuditEntry;
import gt.edu.cunoc.banking.audit.core.readmodel.AuditPage;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class AuditJdbcAdapter implements IAuditLog {

    private final JdbcClient jdbc;

    AuditJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void append(AuditEntry entry) {
        jdbc.sql("""
                INSERT INTO audit_events (event_type, payload, actor, trace_id, occurred_at)
                VALUES (:type, :payload, :actor, :traceId, :occurredAt)
                """)
            .param("type", entry.eventType()).param("payload", entry.payload()).param("actor", entry.actor())
            .param("traceId", entry.traceId(), Types.VARCHAR)
            .param("occurredAt", entry.occurredAt().atOffset(ZoneOffset.UTC))
            .update();
    }

    @Override
    public AuditPage find(String eventType, int page, int size) {
        List<AuditEntry> content = jdbc.sql("""
                SELECT id, event_type, payload, actor, trace_id, occurred_at FROM audit_events
                WHERE :type = '' OR event_type = :type
                ORDER BY id DESC LIMIT :size OFFSET :offset
                """)
            .param("type", orEmpty(eventType)).param("size", size).param("offset", (long) page * size)
            .query((row, n) -> new AuditEntry(row.getLong("id"), row.getString("event_type"),
                row.getString("payload"), row.getString("actor"), row.getString("trace_id"),
                row.getObject("occurred_at", OffsetDateTime.class).toInstant()))
            .list();
        long total = jdbc.sql("SELECT COUNT(*) FROM audit_events WHERE :type = '' OR event_type = :type")
            .param("type", orEmpty(eventType)).query(Long.class).single();
        return new AuditPage(content, page, size, total);
    }

    private static String orEmpty(String eventType) {
        return eventType == null ? "" : eventType;
    }
}
