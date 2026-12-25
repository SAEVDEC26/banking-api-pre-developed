package gt.edu.cunoc.banking.reports.core.event;

import gt.edu.cunoc.banking.reports.core.port.out.IDailyActivityRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Mantiene el reporte al día con los eventos de accounts. El reporte nunca consulta las tablas de accounts:
// puede ir unos instantes atrás, y por eso muestra cuándo se actualizó.
@Component
public class DailyActivityListener {

    private static final ZoneId BANK_ZONE = ZoneId.of("America/Guatemala");

    private final IDailyActivityRepository activity;

    DailyActivityListener(IDailyActivityRepository activity) {
        this.activity = activity;
    }

    // El día es el de la operación, no el de la actualización: un evento atrasado cuenta en su fecha.
    @Transactional
    public void add(String operation, MoneyOperation event) {
        activity.add(LocalDate.ofInstant(event.occurredAt(), BANK_ZONE), operation, event.currency(),
            event.amount(), Instant.now());
    }
}
