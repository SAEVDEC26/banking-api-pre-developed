package gt.edu.cunoc.banking.reports.core.event;

import gt.edu.cunoc.banking.accounts.core.moduleapi.MoneyDeposited;
import gt.edu.cunoc.banking.accounts.core.moduleapi.MoneyWithdrawn;
import gt.edu.cunoc.banking.accounts.core.moduleapi.TransferCompleted;
import gt.edu.cunoc.banking.reports.core.port.out.IDailyActivityRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

// Mantiene el reporte al día con los eventos de accounts, después del commit. El reporte nunca consulta las
// tablas de accounts: puede ir unos instantes atrás, y por eso muestra cuándo se actualizó.
@Component
class DailyActivityListener {

    private static final ZoneId BANK_ZONE = ZoneId.of("America/Guatemala");

    private final IDailyActivityRepository activity;

    DailyActivityListener(IDailyActivityRepository activity) {
        this.activity = activity;
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void on(MoneyDeposited event) {
        add("DEPOSIT", event.amount(), event.currency(), event.occurredAt());
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void on(MoneyWithdrawn event) {
        add("WITHDRAWAL", event.amount(), event.currency(), event.occurredAt());
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void on(TransferCompleted event) {
        add("TRANSFER", event.amount(), event.currency(), event.occurredAt());
    }

    // El día es el de la operación, no el de la actualización: un evento atrasado cuenta en su fecha.
    private void add(String operation, BigDecimal amount, String currency, Instant occurredAt) {
        activity.add(LocalDate.ofInstant(occurredAt, BANK_ZONE), operation, currency, amount, Instant.now());
    }
}
