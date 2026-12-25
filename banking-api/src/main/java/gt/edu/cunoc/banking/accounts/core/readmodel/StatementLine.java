package gt.edu.cunoc.banking.accounts.core.readmodel;

import gt.edu.cunoc.banking.accounts.domain.MovementType;
import gt.edu.cunoc.banking.accounts.domain.OperationType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

// Modelo de lectura: una línea del estado de cuenta, con exactamente las columnas consultadas.
// transferId es null en depósitos y retiros; balanceAfter, en los movimientos más antiguos.
public record StatementLine(OffsetDateTime occurredAt, MovementType movementType, OperationType operation,
        BigDecimal amount, BigDecimal balanceAfter, UUID transferId) {
}
