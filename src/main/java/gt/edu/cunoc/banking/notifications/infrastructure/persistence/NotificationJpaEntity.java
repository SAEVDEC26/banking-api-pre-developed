package gt.edu.cunoc.banking.notifications.infrastructure.persistence;

import gt.edu.cunoc.banking.notifications.domain.Notification;
import gt.edu.cunoc.banking.notifications.domain.NotificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "notifications")
class NotificationJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 254)
    private String recipient;

    @Column(nullable = false, length = 30)
    private String kind;

    @Column(nullable = false, length = 150)
    private String subject;

    @Column(nullable = false, length = 1000)
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private NotificationStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected NotificationJpaEntity() { }

    NotificationJpaEntity(Notification n) {
        this.id = n.getId();
        this.recipient = n.getRecipient();
        this.kind = n.getKind();
        this.subject = n.getSubject();
        this.body = n.getBody();
        this.status = n.getStatus();
        this.attempts = n.getAttempts();
        this.nextAttemptAt = n.getNextAttemptAt();
        this.createdAt = n.getCreatedAt();
    }

    Notification toDomain() {
        return new Notification(id, recipient, kind, subject, body, status, attempts, nextAttemptAt, createdAt);
    }
}
