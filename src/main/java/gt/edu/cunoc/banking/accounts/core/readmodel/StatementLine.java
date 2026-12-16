package gt.edu.cunoc.banking.accounts.core.readmodel;

import gt.edu.cunoc.banking.accounts.domain.MovementType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

// Modelo de lectura: una línea del estado de cuenta, con exactamente las columnas consultadas.
public record StatementLine(OffsetDateTime occurredAt, MovementType movementType, BigDecimal amount,
        UUID transferId) {
}
