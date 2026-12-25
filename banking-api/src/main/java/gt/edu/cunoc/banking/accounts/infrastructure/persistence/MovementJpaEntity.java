package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import gt.edu.cunoc.banking.accounts.domain.Movement;
import gt.edu.cunoc.banking.accounts.domain.MovementType;
import gt.edu.cunoc.banking.accounts.domain.OperationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "movements")
class MovementJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Solo en las transferencias: une el débito con su crédito.
    @Column(name = "transfer_id")
    private UUID transferId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 10)
    private MovementType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OperationType operation;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "balance_after", precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    // Tasa aplicada en una transferencia entre monedas; null si fue en la misma moneda.
    @Column(name = "exchange_rate", precision = 19, scale = 6)
    private BigDecimal exchangeRate;

    @Column(name = "idempotency_key", length = 64, unique = true)
    private String idempotencyKey;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected MovementJpaEntity() { }

    MovementJpaEntity(Movement movement) {
        this.id = movement.getId();
        this.transferId = movement.getTransferId();
        this.accountId = movement.getAccountId();
        this.type = movement.getType();
        this.operation = movement.getOperation();
        this.amount = movement.getAmount();
        this.balanceAfter = movement.getBalanceAfter();
        this.exchangeRate = movement.getExchangeRate();
        this.idempotencyKey = movement.getIdempotencyKey();
        this.occurredAt = movement.getOccurredAt();
    }

    Movement toDomain() {
        return new Movement(id, transferId, accountId, type, operation, amount, balanceAfter, exchangeRate,
            idempotencyKey, occurredAt);
    }
}
