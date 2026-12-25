package gt.edu.cunoc.banking.payments.domain;

import java.math.BigDecimal;
import java.util.UUID;

// Orden de pago hacia otro banco. traceId permite seguir la transferencia en los logs de los dos servicios.
public record PaymentOrder(UUID transferId, String bankCode, String targetAccount, BigDecimal amount,
        String currency, String traceId) {
}
