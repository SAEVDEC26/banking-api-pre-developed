package gt.edu.cunoc.banking.reports.core.port.out;

import gt.edu.cunoc.banking.reports.core.readmodel.DailyActivityLine;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public interface IDailyActivityRepository {

    // Suma una operación al total del día.
    void add(LocalDate date, String operation, String currency, BigDecimal amount, Instant updatedAt);

    List<DailyActivityLine> findByDate(LocalDate date);
}
