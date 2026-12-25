package gt.edu.cunoc.banking.payments.infrastructure.messaging;

import java.math.BigDecimal;
import java.util.UUID;

// Los campos de FundsHeld (lo publica accounts-service) que este servicio usa.
record FundsHeld(UUID transferId, String bankCode, String targetAccount, BigDecimal amount, String currency) {
}
