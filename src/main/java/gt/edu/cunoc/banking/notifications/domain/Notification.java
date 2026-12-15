package gt.edu.cunoc.banking.notifications.domain;

import java.time.Instant;

// Registro de un aviso: a quién, por qué trámite, en qué estado y cuántos intentos.
public class Notification {
    private final Long id;
    private final String recipient;
    private final String kind;
    private NotificationStatus status;
    private int attempts;
    private final Instant createdAt;

    public Notification(Long id, String recipient, String kind, NotificationStatus status,
            int attempts, Instant createdAt) {
        this.id = id;
        this.recipient = recipient;
        this.kind = kind;
        this.status = status;
        this.attempts = attempts;
        this.createdAt = createdAt;
    }

    public static Notification pending(String recipient, String kind) {
        return new Notification(null, recipient, kind, NotificationStatus.PENDIENTE, 0, Instant.now());
    }

    public void markSent() {
        attempts++;
        status = NotificationStatus.ENVIADA;
    }

    public void markFailed() {
        attempts++;
        status = NotificationStatus.FALLIDA;
    }

    public Long getId() { return id; }
    public String getRecipient() { return recipient; }
    public String getKind() { return kind; }
    public NotificationStatus getStatus() { return status; }
    public int getAttempts() { return attempts; }
    public Instant getCreatedAt() { return createdAt; }
}
