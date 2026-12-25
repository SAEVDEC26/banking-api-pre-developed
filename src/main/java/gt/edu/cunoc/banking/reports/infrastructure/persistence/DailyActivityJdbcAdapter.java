package gt.edu.cunoc.banking.reports.infrastructure.persistence;

import gt.edu.cunoc.banking.reports.core.port.out.IDailyActivityRepository;
import gt.edu.cunoc.banking.reports.core.readmodel.DailyActivityLine;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class DailyActivityJdbcAdapter implements IDailyActivityRepository {

    private final JdbcClient jdbc;

    DailyActivityJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // La suma la hace la base (total = total + monto): dos eventos simultáneos no se pisan.
    @Override
    public void add(LocalDate date, String operation, String currency, BigDecimal amount, Instant updatedAt) {
        OffsetDateTime updated = updatedAt.atOffset(ZoneOffset.UTC);
        jdbc.sql("""
                INSERT INTO daily_activity (activity_date, operation, currency, operation_count, total_amount, updated_at)
                VALUES (:date, :operation, :currency, 0, 0, :updated)
                ON CONFLICT DO NOTHING
                """)
            .param("date", date).param("operation", operation).param("currency", currency)
            .param("updated", updated)
            .update();
        jdbc.sql("""
                UPDATE daily_activity
                SET operation_count = operation_count + 1, total_amount = total_amount + :amount, updated_at = :updated
                WHERE activity_date = :date AND operation = :operation AND currency = :currency
                """)
            .param("date", date).param("operation", operation).param("currency", currency)
            .param("amount", amount).param("updated", updated)
            .update();
    }

    @Override
    public List<DailyActivityLine> findByDate(LocalDate date) {
        return jdbc.sql("""
                SELECT operation, currency, operation_count, total_amount, updated_at
                FROM daily_activity WHERE activity_date = :date ORDER BY operation, currency
                """)
            .param("date", date)
            .query((row, n) -> new DailyActivityLine(row.getString("operation"), row.getString("currency"),
                row.getLong("operation_count"), row.getBigDecimal("total_amount"),
                row.getObject("updated_at", OffsetDateTime.class).toInstant()))
            .list();
    }
}
