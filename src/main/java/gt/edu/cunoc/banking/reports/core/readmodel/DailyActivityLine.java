package gt.edu.cunoc.banking.reports.core.readmodel;

import java.math.BigDecimal;
import java.time.Instant;

// Total de un tipo de operación en una moneda durante un día del banco.
public record DailyActivityLine(String operation, String currency, long operationCount, BigDecimal totalAmount,
        Instant updatedAt) {
}
