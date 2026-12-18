package gt.edu.cunoc.banking.accounts.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// Movimiento de una cuenta: Java puro, inmutable. El monto está en la moneda de la cuenta.
// exchangeRate es la tasa aplicada en una transferencia entre monedas; null si fue en la misma moneda.
public class Movement {

    private final Long id;
    private final UUID transferId;
    private final Long accountId;
    private final MovementType type;
    private final BigDecimal amount;
    private final BigDecimal exchangeRate;
    private final Instant occurredAt;

    public Movement(Long id, UUID transferId, Long accountId, MovementType type,
            BigDecimal amount, BigDecimal exchangeRate, Instant occurredAt) {
        this.id = id;
        this.transferId = transferId;
        this.accountId = accountId;
        this.type = type;
        this.amount = amount;
        this.exchangeRate = exchangeRate;
        this.occurredAt = occurredAt;
    }

    public static Movement debit(UUID transferId, Long accountId, BigDecimal amount,
            BigDecimal exchangeRate, Instant occurredAt) {
        return new Movement(null, transferId, accountId, MovementType.DEBIT, amount, exchangeRate, occurredAt);
    }

    public static Movement credit(UUID transferId, Long accountId, BigDecimal amount,
            BigDecimal exchangeRate, Instant occurredAt) {
        return new Movement(null, transferId, accountId, MovementType.CREDIT, amount, exchangeRate, occurredAt);
    }

    public Long getId() { return id; }
    public UUID getTransferId() { return transferId; }
    public Long getAccountId() { return accountId; }
    public MovementType getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getExchangeRate() { return exchangeRate; }
    public Instant getOccurredAt() { return occurredAt; }
}
