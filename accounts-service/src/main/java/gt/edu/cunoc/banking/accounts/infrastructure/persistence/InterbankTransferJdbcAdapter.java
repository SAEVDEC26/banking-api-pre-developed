package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import gt.edu.cunoc.banking.accounts.core.port.out.IInterbankTransferRepository;
import gt.edu.cunoc.banking.accounts.domain.Currency;
import gt.edu.cunoc.banking.accounts.domain.InterbankTransfer;
import gt.edu.cunoc.banking.accounts.domain.InterbankTransferStatus;
import gt.edu.cunoc.banking.accounts.domain.Money;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
class InterbankTransferJdbcAdapter implements IInterbankTransferRepository {

    private static final String SELECT = """
        SELECT id, account_id, holder_id, bank_code, target_account, amount, currency, idempotency_key, created_at,
               status, accepted, reason, failed_attempts, updated_at
        FROM interbank_transfers
        """;

    private final JdbcClient jdbc;

    InterbankTransferJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void add(InterbankTransfer transfer) {
        jdbc.sql("""
                INSERT INTO interbank_transfers (id, account_id, holder_id, bank_code, target_account, amount,
                    currency, status, failed_attempts, idempotency_key, trace_id, created_at, updated_at)
                VALUES (:id, :account, :holder, :bank, :target, :amount, :currency, :status, 0, :key, :trace,
                    :created, :created)
                """)
            .param("id", transfer.getId()).param("account", transfer.getAccountId())
            .param("holder", transfer.getHolderId()).param("bank", transfer.getBankCode())
            .param("target", transfer.getTargetAccount()).param("amount", transfer.getAmount().amount())
            .param("currency", transfer.getAmount().currency().name()).param("status", transfer.getStatus().name())
            .param("key", transfer.getIdempotencyKey()).param("trace", MDC.get("traceId"))
            .param("created", timestamp(transfer.getCreatedAt()))
            .update();
    }

    @Override
    public void update(InterbankTransfer transfer) {
        jdbc.sql("""
                UPDATE interbank_transfers SET status = :status, accepted = :accepted, reason = :reason,
                    failed_attempts = :attempts, updated_at = :updated
                WHERE id = :id
                """)
            .param("status", transfer.getStatus().name()).param("accepted", transfer.getAccepted())
            .param("reason", transfer.getReason()).param("attempts", transfer.getFailedAttempts())
            .param("updated", timestamp(transfer.getUpdatedAt())).param("id", transfer.getId())
            .update();
    }

    @Override
    public Optional<InterbankTransfer> findById(UUID id) {
        return jdbc.sql(SELECT + "WHERE id = :id").param("id", id)
            .query(InterbankTransferJdbcAdapter::toDomain).optional();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<InterbankTransfer> findByIdForUpdate(UUID id) {
        return jdbc.sql(SELECT + "WHERE id = :id FOR UPDATE").param("id", id)
            .query(InterbankTransferJdbcAdapter::toDomain).optional();
    }

    @Override
    public Optional<InterbankTransfer> findByIdempotencyKey(String idempotencyKey) {
        return jdbc.sql(SELECT + "WHERE idempotency_key = :key").param("key", idempotencyKey)
            .query(InterbankTransferJdbcAdapter::toDomain).optional();
    }

    @Override
    public List<PendingTransfer> findAnswered() {
        return jdbc.sql("""
                SELECT id, trace_id FROM interbank_transfers WHERE status IN ('SENT', 'COMPENSATING')
                ORDER BY updated_at LIMIT 50
                """).query(PendingTransfer.class).list();
    }

    @Override
    public List<PendingTransfer> findUnansweredSince(Instant limit) {
        return jdbc.sql("""
                SELECT id, trace_id FROM interbank_transfers WHERE status = 'FUNDS_HELD' AND updated_at < :limit
                ORDER BY updated_at LIMIT 50
                """).param("limit", timestamp(limit)).query(PendingTransfer.class).list();
    }

    private static InterbankTransfer toDomain(ResultSet row, int number) throws SQLException {
        return new InterbankTransfer(row.getObject("id", UUID.class), row.getLong("account_id"),
            row.getLong("holder_id"), row.getString("bank_code"), row.getString("target_account"),
            new Money(row.getBigDecimal("amount"), Currency.valueOf(row.getString("currency"))),
            row.getString("idempotency_key"), row.getObject("created_at", OffsetDateTime.class).toInstant(),
            InterbankTransferStatus.valueOf(row.getString("status")), row.getObject("accepted", Boolean.class),
            row.getString("reason"), row.getInt("failed_attempts"),
            row.getObject("updated_at", OffsetDateTime.class).toInstant());
    }

    private static OffsetDateTime timestamp(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
