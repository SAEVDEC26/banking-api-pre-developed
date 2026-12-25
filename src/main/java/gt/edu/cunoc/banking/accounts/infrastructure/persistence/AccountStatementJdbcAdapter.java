package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import gt.edu.cunoc.banking.accounts.core.port.out.IAccountStatementQueryRepository;
import gt.edu.cunoc.banking.accounts.core.readmodel.StatementLine;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Adaptador de lectura con SQL propio: JdbcClient y parámetros con nombre (nunca texto concatenado).
@Component
class AccountStatementJdbcAdapter implements IAccountStatementQueryRepository {

    private final JdbcClient jdbc;

    AccountStatementJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<StatementLine> findLines(Long accountId, OffsetDateTime from, OffsetDateTime to) {
        return jdbc.sql("""
                SELECT occurred_at, movement_type, operation, amount, balance_after, transfer_id
                FROM movements
                WHERE account_id = :accountId
                  AND occurred_at >= :from AND occurred_at < :to
                ORDER BY occurred_at, id
                """)
            .param("accountId", accountId)
            .param("from", from)
            .param("to", to)
            .query(StatementLine.class)
            .list();
    }
}
