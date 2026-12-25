package gt.edu.cunoc.banking.accounts.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// Estado de la SAGA. Cada método es una transición y devuelve false si ya no corresponde: así un mensaje
// repetido o dos réplicas a la vez no mueven el dinero dos veces.
public class InterbankTransfer {

    static final int MAX_FAILED_ATTEMPTS = 5;

    private final UUID id;
    private final Long accountId;
    private final Long holderId;
    private final String bankCode;
    private final String targetAccount;
    private final Money amount;
    private final String idempotencyKey;
    private final Instant createdAt;
    private InterbankTransferStatus status;
    private Boolean accepted;
    private String reason;
    private int failedAttempts;
    private Instant updatedAt;

    public InterbankTransfer(Account account, String bankCode, String targetAccount, Money amount,
            String idempotencyKey, Instant now) {
        this(UUID.randomUUID(), account.getId(), account.getCustomerId(), bankCode, targetAccount, amount,
            idempotencyKey, now, InterbankTransferStatus.FUNDS_HELD, null, null, 0, now);
    }

    public InterbankTransfer(UUID id, Long accountId, Long holderId, String bankCode, String targetAccount,
            Money amount, String idempotencyKey, Instant createdAt, InterbankTransferStatus status,
            Boolean accepted, String reason, int failedAttempts, Instant updatedAt) {
        this.id = id;
        this.accountId = accountId;
        this.holderId = holderId;
        this.bankCode = bankCode;
        this.targetAccount = targetAccount;
        this.amount = amount;
        this.idempotencyKey = idempotencyKey;
        this.createdAt = createdAt;
        this.status = status;
        this.accepted = accepted;
        this.reason = reason;
        this.failedAttempts = failedAttempts;
        this.updatedAt = updatedAt;
    }

    // Solo vale la primera respuesta. Puede llegar tarde, con la transferencia ya en revisión.
    public boolean answered(boolean accepted, String reason, Instant now) {
        if (this.accepted != null) {
            return false;
        }
        this.accepted = accepted;
        this.reason = reason;
        moveTo(accepted ? InterbankTransferStatus.SENT : InterbankTransferStatus.COMPENSATING, now);
        return true;
    }

    public boolean completed(Instant now) {
        return moveFrom(InterbankTransferStatus.SENT, InterbankTransferStatus.COMPLETED, now);
    }

    public boolean cancelled(Instant now) {
        return moveFrom(InterbankTransferStatus.COMPENSATING, InterbankTransferStatus.CANCELLED, now);
    }

    // Sin respuesta no se sabe si el dinero llegó: se revisa, no se libera.
    public boolean unanswered(Instant now) {
        if (!moveFrom(InterbankTransferStatus.FUNDS_HELD, InterbankTransferStatus.UNDER_REVIEW, now)) {
            return false;
        }
        reason = "El otro banco no respondió a tiempo";
        return true;
    }

    // Falló el paso final. Devuelve true cuando se agotan los intentos y pasa a revisión.
    public boolean stepFailed(Instant now) {
        if (status != InterbankTransferStatus.SENT && status != InterbankTransferStatus.COMPENSATING) {
            return false;
        }
        failedAttempts++;
        if (failedAttempts < MAX_FAILED_ATTEMPTS) {
            return false;
        }
        moveTo(InterbankTransferStatus.UNDER_REVIEW, now);
        return true;
    }

    // ¿Es la misma petición? Distingue un reintento de una clave reutilizada por error.
    public boolean matches(Long accountId, String bankCode, String targetAccount, BigDecimal amount) {
        return this.accountId.equals(accountId) && this.bankCode.equals(bankCode)
            && this.targetAccount.equals(targetAccount) && this.amount.amount().compareTo(amount) == 0;
    }

    private boolean moveFrom(InterbankTransferStatus expected, InterbankTransferStatus next, Instant now) {
        if (status != expected) {
            return false;
        }
        moveTo(next, now);
        return true;
    }

    private void moveTo(InterbankTransferStatus next, Instant now) {
        status = next;
        updatedAt = now;
    }

    public UUID getId() { return id; }

    public Long getAccountId() { return accountId; }

    public Long getHolderId() { return holderId; }

    public String getBankCode() { return bankCode; }

    public String getTargetAccount() { return targetAccount; }

    public Money getAmount() { return amount; }

    public String getIdempotencyKey() { return idempotencyKey; }

    public Instant getCreatedAt() { return createdAt; }

    public InterbankTransferStatus getStatus() { return status; }

    public Boolean getAccepted() { return accepted; }

    public String getReason() { return reason; }

    public int getFailedAttempts() { return failedAttempts; }

    public Instant getUpdatedAt() { return updatedAt; }
}
