package gt.edu.cunoc.banking.notifications.core.event;

import java.math.BigDecimal;

// Lo que este servicio lee de una transferencia. holderId es el titular de la cuenta de origen.
public record TransferCompleted(Long sourceAccountId, Long targetAccountId, Long holderId, BigDecimal amount,
        String currency) {
}
