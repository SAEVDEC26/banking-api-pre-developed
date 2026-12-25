package gt.edu.cunoc.banking.reports.core.event;

import java.math.BigDecimal;
import java.time.Instant;

// Lo que el reporte lee de MoneyDeposited, MoneyWithdrawn y TransferCompleted: los tres traen estos campos.
public record MoneyOperation(BigDecimal amount, String currency, Instant occurredAt) {
}
