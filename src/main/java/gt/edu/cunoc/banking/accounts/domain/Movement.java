package gt.edu.cunoc.banking.accounts.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// Movimiento de una cuenta: Java puro, inmutable. El monto está en la moneda de la cuenta.
// transferId solo existe en las transferencias; idempotencyKey, en depósitos y retiros.
// exchangeRate es la tasa aplicada en una transferencia entre monedas; null si fue en la misma moneda.
public class Movement {
    private final Long id;
    private final UUID transferId;
    private final Long accountId;
    private final MovementType type;
    private final OperationType operation;
    private final BigDecimal amount;
    private final BigDecimal balanceAfter;
    private final BigDecimal exchangeRate;
    private final String idempotencyKey;
    private final Instant occurredAt;

    public Movement(Long id, UUID transferId, Long accountId, MovementType type, OperationType operation,
            BigDecimal amount, BigDecimal balanceAfter, BigDecimal exchangeRate, String idempotencyKey,
            Instant occurredAt) {
        this.id = id;
        this.transferId = transferId;
        this.accountId = accountId;
        this.type = type;
        this.operation = operation;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.exchangeRate = exchangeRate;
        this.idempotencyKey = idempotencyKey;
        this.occurredAt = occurredAt;
    }

    public static Movement deposit(Account account, Money amount, String idempotencyKey, Instant occurredAt) {
        return new Movement(null, null, account.getId(), MovementType.CREDIT, OperationType.DEPOSIT,
            amount.amount(), account.getBalance().amount(), null, idempotencyKey, occurredAt);
    }

    public static Movement withdrawal(Account account, Money amount, String idempotencyKey, Instant occurredAt) {
        return new Movement(null, null, account.getId(), MovementType.DEBIT, OperationType.WITHDRAWAL,
            amount.amount(), account.getBalance().amount(), null, idempotencyKey, occurredAt);
    }

    public static Movement transferDebit(UUID transferId, Account source, Money amount,
            BigDecimal exchangeRate, Instant occurredAt) {
        return new Movement(null, transferId, source.getId(), MovementType.DEBIT, OperationType.TRANSFER,
            amount.amount(), source.getBalance().amount(), exchangeRate, null, occurredAt);
    }

    public static Movement transferCredit(UUID transferId, Account target, Money amount,
            BigDecimal exchangeRate, Instant occurredAt) {
        return new Movement(null, transferId, target.getId(), MovementType.CREDIT, OperationType.TRANSFER,
            amount.amount(), target.getBalance().amount(), exchangeRate, null, occurredAt);
    }

    // ¿Es la misma operación? Sirve para distinguir un reintento de una clave reutilizada por error.
    public boolean matches(Long accountId, OperationType operation, BigDecimal amount) {
        return this.accountId.equals(accountId) && this.operation == operation
            && this.amount.compareTo(amount) == 0;
    }

    public Long getId() { return id; }
    public UUID getTransferId() { return transferId; }
    public Long getAccountId() { return accountId; }
    public MovementType getType() { return type; }
    public OperationType getOperation() { return operation; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public BigDecimal getExchangeRate() { return exchangeRate; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Instant getOccurredAt() { return occurredAt; }
}
