package gt.edu.cunoc.banking.payments.infrastructure.persistence;

import gt.edu.cunoc.banking.payments.core.port.out.IPaymentOrderRepository;
import gt.edu.cunoc.banking.payments.domain.BankAnswer;
import gt.edu.cunoc.banking.payments.domain.PaymentOrder;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class PaymentOrderJdbcAdapter implements IPaymentOrderRepository {

    private static final Duration RETRY_DELAY = Duration.ofSeconds(10);

    private final JdbcClient jdbc;

    PaymentOrderJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void add(PaymentOrder order) {
        jdbc.sql("""
                INSERT INTO payment_orders (transfer_id, bank_code, target_account, amount, currency, trace_id, status,
                    received_at, next_attempt_at)
                VALUES (:id, :bank, :target, :amount, :currency, :trace, 'PENDING', :now, :now)
                ON CONFLICT DO NOTHING
                """)
            .param("id", order.transferId()).param("bank", order.bankCode())
            .param("target", order.targetAccount()).param("amount", order.amount())
            .param("currency", order.currency()).param("trace", order.traceId()).param("now", OffsetDateTime.now())
            .update();
    }

    @Override
    public List<PaymentOrder> findPending() {
        return jdbc.sql("""
                SELECT transfer_id, bank_code, target_account, amount, currency, trace_id FROM payment_orders
                WHERE status = 'PENDING' AND next_attempt_at <= :now ORDER BY next_attempt_at LIMIT 50
                """).param("now", OffsetDateTime.now()).query(PaymentOrder.class).list();
    }

    @Override
    public void retryLater(UUID transferId) {
        jdbc.sql("UPDATE payment_orders SET next_attempt_at = :next WHERE transfer_id = :id AND status = 'PENDING'")
            .param("next", OffsetDateTime.now().plus(RETRY_DELAY)).param("id", transferId)
            .update();
    }

    @Override
    public boolean answer(UUID transferId, BankAnswer answer) {
        return jdbc.sql("""
                UPDATE payment_orders SET status = :status, reason = :reason, answered_at = :now
                WHERE transfer_id = :id AND status = 'PENDING'
                """)
            .param("status", answer.accepted() ? "ACCEPTED" : "REJECTED").param("reason", answer.reason())
            .param("now", OffsetDateTime.now()).param("id", transferId)
            .update() == 1;
    }
}
