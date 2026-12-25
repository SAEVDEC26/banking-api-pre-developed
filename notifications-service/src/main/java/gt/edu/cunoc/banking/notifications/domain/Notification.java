package gt.edu.cunoc.banking.notifications.domain;

import java.time.Instant;

// Registro de un aviso: a quién, por qué trámite, en qué estado, cuántos intentos y cuándo toca el siguiente.
public class Notification {
    private final Long id;
    private final String recipient;
    private final String kind;
    private final String subject;
    private final String body;
    private NotificationStatus status;
    private int attempts;
    private Instant nextAttemptAt;
    private final Instant createdAt;

    public Notification(Long id, String recipient, String kind, String subject, String body,
            NotificationStatus status, int attempts, Instant nextAttemptAt, Instant createdAt) {
        this.id = id;
        this.recipient = recipient;
        this.kind = kind;
        this.subject = subject;
        this.body = body;
        this.status = status;
        this.attempts = attempts;
        this.nextAttemptAt = nextAttemptAt;
        this.createdAt = createdAt;
    }

    public static Notification pending(String recipient, String kind, String subject, String body) {
        Instant now = Instant.now();
        return new Notification(null, recipient, kind, subject, body, NotificationStatus.PENDIENTE, 0, now, now);
    }

    public void markSent() {
        attempts++;
        status = NotificationStatus.ENVIADA;
        nextAttemptAt = null;
    }

    // Sigue PENDIENTE mientras queden intentos; después queda FALLIDA y ya no se reintenta.
    public void markFailed(RetryPolicy policy, Instant now) {
        attempts++;
        nextAttemptAt = policy.nextAttempt(attempts, now).orElse(null);
        status = nextAttemptAt == null ? NotificationStatus.FALLIDA : NotificationStatus.PENDIENTE;
    }

    public Long getId() { return id; }
    public String getRecipient() { return recipient; }
    public String getKind() { return kind; }
    public String getSubject() { return subject; }
    public String getBody() { return body; }
    public NotificationStatus getStatus() { return status; }
    public int getAttempts() { return attempts; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public Instant getCreatedAt() { return createdAt; }
}
