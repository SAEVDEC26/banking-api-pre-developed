package gt.edu.cunoc.banking.reports.usecases.dailyactivity.core;

import gt.edu.cunoc.banking.reports.core.readmodel.DailyActivityLine;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

// lastUpdatedAt es null si ese día todavía no tiene operaciones.
public record DailyActivityResult(LocalDate date, Instant lastUpdatedAt, List<DailyActivityLine> lines) {
}
